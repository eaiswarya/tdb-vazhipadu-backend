package com.tdb.vazhipadu.offering;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class OfferingDtos {

    private OfferingDtos() {
    }

    /** {@code active} is optional and defaults to true, so a new offering is bookable unless stated otherwise. */
    public record OfferingRequest(
            @NotBlank @Size(max = 200) String name,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            Boolean active) {

        boolean activeOrDefault() {
            return active == null || active;
        }
    }

    public record OfferingResponse(Long id, Long templeId, String name, BigDecimal price, boolean active) {

        static OfferingResponse from(Offering o) {
            return new OfferingResponse(o.getId(), o.getTempleId(), o.getName(), o.getPrice(), o.isActive());
        }
    }
}
