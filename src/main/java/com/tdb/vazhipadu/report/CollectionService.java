package com.tdb.vazhipadu.report;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.order.OrderService;
import com.tdb.vazhipadu.temple.TempleService;

@Service
public class CollectionService {

    private final CollectionRepository collections;
    private final TempleService temples;

    public CollectionService(CollectionRepository collections, TempleService temples) {
        this.collections = collections;
        this.temples = temples;
    }

    /**
     * The IST day is the half-open UTC range [date 00:00 IST, next day 00:00 IST), so an order placed at
     * 00:15 IST belongs to that date even though it is still the previous day in UTC.
     */
    @Transactional(readOnly = true)
    public CollectionReport daily(Long templeId, LocalDate date) {
        temples.require(templeId);
        Instant from = date.atStartOfDay(OrderService.IST).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(OrderService.IST).toInstant();
        List<OfferingCollection> rows = collections.collectionByOffering(templeId, from, to);
        // Summed from the rows themselves, so the total can never disagree with the lines finance checks.
        BigDecimal total = rows.stream()
                .map(OfferingCollection::amount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        return new CollectionReport(templeId, date, OrderService.IST.getId(), rows, total);
    }
}
