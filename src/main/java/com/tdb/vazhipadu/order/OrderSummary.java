package com.tdb.vazhipadu.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** One row of a search result. Lines are left out so a page costs one query, not one per order. */
public record OrderSummary(
        Long id,
        LocalDate bookingDate,
        String devoteeName,
        String devoteePhone,
        Nakshatra nakshatra,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant placedAt) {

    static OrderSummary from(Order order) {
        return new OrderSummary(order.getId(), order.getBookingDate(), order.getDevoteeName(),
                order.getDevoteePhone(), order.getNakshatra(), order.getStatus(), order.getTotalAmount(),
                order.getPlacedAt());
    }
}
