package com.tdb.vazhipadu.offering;

import java.math.BigDecimal;

public record OfferingResponse(Long id, Long templeId, String name, BigDecimal price, boolean active,
                               Integer dailyLimit) {

    static OfferingResponse from(Offering offering) {
        return new OfferingResponse(offering.getId(), offering.getTemple().getId(), offering.getName(),
                offering.getPrice(), offering.isActive(), offering.getDailyLimit());
    }
}
