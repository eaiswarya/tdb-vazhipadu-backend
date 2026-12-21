package com.tdb.vazhipadu.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A temple's collection for one IST day. {@code totalAmount} is always the sum of the offerings' amounts. */
public record CollectionReport(Long templeId, LocalDate date, String timeZone, List<OfferingCollection> offerings,
                               BigDecimal totalAmount) {
}
