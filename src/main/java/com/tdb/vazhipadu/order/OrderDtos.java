package com.tdb.vazhipadu.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class OrderDtos {

    private OrderDtos() {
    }

    /** No price or total fields: the server computes them from the catalogue. Unknown JSON fields are ignored. */
    public record OrderRequest(
            @NotBlank @Size(max = 200) String devoteeName,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "must be a 10-digit Indian mobile number")
            String devoteePhone,
            @NotNull Nakshatra nakshatra,
            @NotNull LocalDate bookingDate,
            @NotEmpty @Size(max = 20) List<@Valid @NotNull OrderItemRequest> items) {
    }

    public record OrderItemRequest(
            @NotNull Long offeringId,
            @NotNull @Min(1) @Max(100) Integer quantity) {
    }

    public record OrderLineResponse(Long offeringId, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {

        static OrderLineResponse from(OrderLine l) {
            return new OrderLineResponse(l.getOfferingId(), l.getUnitPrice(), l.getQuantity(), l.getLineTotal());
        }
    }

    public record OrderResponse(Long id, Long templeId, String devoteeName, String devoteePhone, Nakshatra nakshatra,
                                LocalDate bookingDate, OrderStatus status, BigDecimal totalAmount, Instant placedAt,
                                List<OrderLineResponse> items) {

        static OrderResponse from(TempleOrder o) {
            return new OrderResponse(o.getId(), o.getTempleId(), o.getDevoteeName(), o.getDevoteePhone(),
                    o.getNakshatra(), o.getBookingDate(), o.getStatus(), o.getTotalAmount(), o.getPlacedAt(),
                    o.getLines().stream().map(OrderLineResponse::from).toList());
        }
    }
}
