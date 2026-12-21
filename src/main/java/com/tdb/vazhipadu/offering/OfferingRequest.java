package com.tdb.vazhipadu.offering;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Used for both create and full update (PUT). Every field is required except {@code dailyLimit} (null = unlimited). */
public record OfferingRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @NotNull Boolean active,
        @Min(1) Integer dailyLimit) {
}
