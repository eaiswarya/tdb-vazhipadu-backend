package com.tdb.vazhipadu.order;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.common.InvalidRequestException;
import com.tdb.vazhipadu.common.NotFoundException;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.order.OrderDtos.OrderItemRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderPage;
import com.tdb.vazhipadu.order.OrderDtos.OrderSummary;
import com.tdb.vazhipadu.order.OrderDtos.OrderRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderResponse;
import com.tdb.vazhipadu.temple.TempleService;

@Service
public class OrderService {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final OrderRepository orders;
    private final OrderLineRepository orderLines;
    private final OfferingRepository offerings;
    private final TempleService temples;
    private final Clock clock;

    public OrderService(OrderRepository orders, OrderLineRepository orderLines, OfferingRepository offerings,
                        TempleService temples, Clock clock) {
        this.orders = orders;
        this.orderLines = orderLines;
        this.offerings = offerings;
        this.temples = temples;
        this.clock = clock;
    }

    @Transactional
    public OrderResponse place(Long templeId, OrderRequest req) {
        temples.require(templeId);
        Instant now = clock.instant();
        if (req.bookingDate().isBefore(LocalDate.ofInstant(now, IST))) {
            throw new InvalidRequestException("bookingDate must be today or later (IST)");
        }

        Set<Long> seen = new HashSet<>();
        for (OrderItemRequest item : req.items()) {
            if (!seen.add(item.offeringId())) {
                throw new InvalidRequestException("Offering " + item.offeringId() + " appears more than once; send one line with the total quantity");
            }
        }

        // Lock the offering rows first (ascending id), so the booked-quantity check below and the insert
        // happen while no other order for these offerings can run the same check. Released at commit.
        Map<Long, Offering> byId = offerings.findAllForUpdate(seen).stream()
                .collect(Collectors.toMap(Offering::getId, Function.identity()));

        TempleOrder order = new TempleOrder(templeId, req.devoteeName().trim(), req.devoteePhone(),
                req.nakshatra(), req.bookingDate(), now);
        for (OrderItemRequest item : req.items()) {
            Offering offering = byId.get(item.offeringId());
            if (offering == null || !offering.getTempleId().equals(templeId)) {
                throw new InvalidRequestException("Offering " + item.offeringId() + " does not exist at temple " + templeId);
            }
            if (!offering.isActive()) {
                throw new BusinessRuleException("OFFERING_INACTIVE", "Offering '" + offering.getName() + "' is not currently available");
            }
            checkDailyLimit(offering, req.bookingDate(), item.quantity());
            order.addLine(offering.getId(), offering.getPrice(), item.quantity());
        }
        return OrderResponse.from(orders.save(order));
    }

    /** Must be called while holding the offering's row lock. */
    private void checkDailyLimit(Offering offering, LocalDate date, int quantity) {
        Integer limit = offering.getDailyLimit();
        if (limit == null) {
            return;
        }
        long booked = orderLines.bookedQuantity(offering.getTempleId(), offering.getId(), date);
        if (booked + quantity > limit) {
            long remaining = Math.max(0, limit - booked);
            throw new BusinessRuleException("DAILY_LIMIT_EXCEEDED", "Only " + remaining + " of '" + offering.getName()
                    + "' left for " + date + " (daily limit " + limit + ")");
        }
    }

    @Transactional(readOnly = true)
    public OrderPage search(Long templeId, LocalDate date, OrderStatus status, String phone, Long cursor, int size) {
        temples.require(templeId);
        List<TempleOrder> rows = orders.search(templeId, date, status, phone, cursor, size + 1);
        boolean hasMore = rows.size() > size;
        List<TempleOrder> page = hasMore ? rows.subList(0, size) : rows;
        Long nextCursor = hasMore ? page.get(page.size() - 1).getId() : null;
        return new OrderPage(page.stream().map(OrderSummary::from).toList(), nextCursor);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return OrderResponse.from(require(id));
    }

    /**
     * Soft-cancels a confirmed order. Daily limits and the collection report count CONFIRMED orders only,
     * so the cancelled quantity is freed and the amount leaves the report without touching anything else.
     */
    @Transactional
    public OrderResponse cancel(Long id) {
        TempleOrder order = require(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw alreadyCancelled(id);
        }
        Instant now = clock.instant();
        if (order.getBookingDate().isBefore(LocalDate.ofInstant(now, IST))) {
            throw new BusinessRuleException("ORDER_ALREADY_PERFORMED",
                    "Order " + id + " was for " + order.getBookingDate() + " and can no longer be cancelled");
        }
        // Conditional update: if a concurrent request cancelled it first, 0 rows change and this one gets 409.
        if (orders.cancelIfConfirmed(id, now) == 0) {
            throw alreadyCancelled(id);
        }
        return OrderResponse.from(require(id));
    }

    private TempleOrder require(Long id) {
        return orders.findById(id).orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }

    private static BusinessRuleException alreadyCancelled(Long id) {
        return new BusinessRuleException("ORDER_ALREADY_CANCELLED", "Order " + id + " is already cancelled");
    }
}
