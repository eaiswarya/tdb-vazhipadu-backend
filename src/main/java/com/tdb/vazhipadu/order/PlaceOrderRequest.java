package com.tdb.vazhipadu.order;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** No total is accepted from the client: the server computes it from the offering prices. */
public record PlaceOrderRequest(
        @NotNull Long templeId,
        @NotNull LocalDate bookingDate,
        @NotBlank @Size(max = 200) String devoteeName,
        @NotNull @Pattern(regexp = "[6-9]\\d{9}", message = "must be a 10-digit Indian mobile number")
        String devoteePhone,
        @NotNull Nakshatra nakshatra,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull OrderItemRequest> items) {
}
