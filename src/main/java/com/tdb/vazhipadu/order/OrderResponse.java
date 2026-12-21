package com.tdb.vazhipadu.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrderResponse(
        Long id,
        Long templeId,
        LocalDate bookingDate,
        String devoteeName,
        String devoteePhone,
        Nakshatra nakshatra,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant placedAt,
        Instant cancelledAt,
        List<Line> lines) {

    public record Line(Long offeringId, String offeringName, int quantity, BigDecimal unitPrice,
                       BigDecimal lineTotal) {
    }

    /** Must be called inside a transaction: it walks the lazy lines and offerings. */
    static OrderResponse from(Order order) {
        List<Line> lines = order.getLines().stream()
                .map(l -> new Line(l.getOffering().getId(), l.getOffering().getName(), l.getQuantity(),
                        l.getUnitPrice(), l.getLineTotal()))
                .toList();
        return new OrderResponse(order.getId(), order.getTemple().getId(), order.getBookingDate(),
                order.getDevoteeName(), order.getDevoteePhone(), order.getNakshatra(), order.getStatus(),
                order.getTotalAmount(), order.getPlacedAt(), order.getCancelledAt(), lines);
    }
}
