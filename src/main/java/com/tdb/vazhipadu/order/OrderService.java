package com.tdb.vazhipadu.order;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.common.InvalidFieldException;
import com.tdb.vazhipadu.common.NotFoundException;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleService;

@Service
public class OrderService {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");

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

    /**
     * Places an order in one transaction. The offerings are row-locked first, so the daily-limit check and the
     * insert happen while no other order can book the same offerings; concurrent orders queue on the lock.
     */
    @Transactional
    public OrderResponse place(PlaceOrderRequest request) {
        Instant now = clock.instant();   // read once: the date check and placedAt must agree around midnight
        LocalDate todayInIst = now.atZone(IST).toLocalDate();
        if (request.bookingDate().isBefore(todayInIst)) {
            throw new InvalidFieldException("bookingDate", "must be today or later (IST)");
        }
        Temple temple = temples.require(request.templeId());

        // Merge duplicate lines for the same offering; TreeMap keeps a stable, ascending id order.
        Map<Long, Integer> quantityByOfferingId = new TreeMap<>();
        request.items().forEach(i -> quantityByOfferingId.merge(i.offeringId(), i.quantity(), Integer::sum));

        Map<Long, Offering> found = offerings.findAllForUpdate(quantityByOfferingId.keySet()).stream()
                .collect(Collectors.toMap(Offering::getId, Function.identity()));

        Order order = new Order(temple, request.bookingDate(), request.devoteeName().strip(),
                request.devoteePhone(), request.nakshatra(), now);
        quantityByOfferingId.forEach((offeringId, quantity) -> {
            Offering offering = found.get(offeringId);
            if (offering == null) {
                throw new NotFoundException("Offering " + offeringId + " not found");
            }
            if (!offering.getTemple().getId().equals(temple.getId())) {
                throw new BusinessRuleException("OFFERING_NOT_IN_TEMPLE",
                        "Offering " + offeringId + " does not belong to temple " + temple.getId());
            }
            if (!offering.isActive()) {
                throw new BusinessRuleException("OFFERING_INACTIVE", "Offering " + offeringId + " is inactive");
            }
            checkDailyLimit(offering, request.bookingDate(), quantity);
            order.addLine(offering, quantity);
        });
        return OrderResponse.from(orders.save(order));
    }

    private void checkDailyLimit(Offering offering, LocalDate bookingDate, int quantity) {
        Integer limit = offering.getDailyLimit();
        if (limit == null) {
            return;
        }
        long booked = orderLines.bookedQuantity(offering.getId(), bookingDate);
        if (booked + quantity > limit) {
            throw new BusinessRuleException("DAILY_LIMIT_EXCEEDED", "Offering %d has %d of %d left on %s"
                    .formatted(offering.getId(), Math.max(0, limit - booked), limit, bookingDate));
        }
    }

    /** Fetches one extra row to learn whether a next page exists, without a COUNT over the whole table. */
    @Transactional(readOnly = true)
    public OrderPage search(Long templeId, LocalDate date, OrderStatus status, String phone, Long cursor, int size) {
        temples.require(templeId);
        List<Order> rows = orders.search(templeId, date, status, phone, cursor, size + 1);
        boolean hasNext = rows.size() > size;
        List<Order> page = hasNext ? rows.subList(0, size) : rows;
        Long nextCursor = hasNext ? page.get(page.size() - 1).getId() : null;
        return new OrderPage(page.stream().map(OrderSummary::from).toList(), nextCursor);
    }

    @Transactional
    public OrderResponse cancel(Long id) {
        Order order = orders.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
        Instant now = clock.instant();
        // Once the ritual date is over the vazhipadu has been performed, and that day may already be reconciled.
        if (order.getBookingDate().isBefore(now.atZone(IST).toLocalDate())) {
            throw new BusinessRuleException("ORDER_ALREADY_PERFORMED",
                    "Order " + id + " was for " + order.getBookingDate() + " and can no longer be cancelled");
        }
        order.cancel(now);
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return orders.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }
}
