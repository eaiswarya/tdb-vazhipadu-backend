package com.tdb.vazhipadu.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** {@code totalAmount} is always the sum of {@code offerings[].amount}. */
public record DailyCollectionReport(Long templeId, LocalDate date, String timezone, BigDecimal totalAmount,
                                    long orderCount, List<OfferingCollection> offerings) {
}
