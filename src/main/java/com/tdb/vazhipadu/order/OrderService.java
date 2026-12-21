package com.tdb.vazhipadu.order;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
    private final OfferingRepository offerings;
    private final TempleService temples;
    private final Clock clock;

    public OrderService(OrderRepository orders, OfferingRepository offerings, TempleService temples, Clock clock) {
        this.orders = orders;
        this.offerings = offerings;
        this.temples = temples;
        this.clock = clock;
    }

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

        Map<Long, Offering> found = offerings.findAllById(quantityByOfferingId.keySet()).stream()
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
            order.addLine(offering, quantity);
        });
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return orders.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }
}
