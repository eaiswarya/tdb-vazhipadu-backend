package com.tdb.vazhipadu.report;

import java.math.BigDecimal;

/**
 * One offering's share of a day's collection. Component types match what HQL returns for the aggregates:
 * {@code sum(int)} is {@code Long}, {@code sum(BigDecimal)} is {@code BigDecimal}.
 */
public record OfferingCollection(Long offeringId, String offeringName, Long quantity, BigDecimal amount) {
}
