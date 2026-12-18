package com.tdb.vazhipadu.report;

import java.math.BigDecimal;

/** One offering's line in the daily collection: how many were booked and the amount collected for them. */
public record OfferingCollection(Long offeringId, String offeringName, long quantity, BigDecimal amount) {
}
