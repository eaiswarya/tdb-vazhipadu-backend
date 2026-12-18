package com.tdb.vazhipadu.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.temple.TempleService;

@Service
public class CollectionReportService {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final CollectionReportRepository reports;
    private final TempleService temples;

    public CollectionReportService(CollectionReportRepository reports, TempleService temples) {
        this.reports = reports;
        this.temples = temples;
    }

    /**
     * Money collected on an IST calendar day: confirmed orders whose placed_at falls in
     * [date 00:00 IST, date+1 00:00 IST). Cancelled orders are excluded.
     */
    @Transactional(readOnly = true)
    public DailyCollectionReport dailyCollection(Long templeId, LocalDate date) {
        temples.require(templeId);
        Instant from = date.atStartOfDay(IST).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(IST).toInstant();

        List<OfferingCollection> offerings = reports.collectionByOffering(templeId, from, to);
        // Total is built from the same rows it is shown with, so it always equals the sum of the offerings.
        BigDecimal total = offerings.stream()
                .map(OfferingCollection::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.UNNECESSARY);
        long orderCount = reports.confirmedOrderCount(templeId, from, to);
        return new DailyCollectionReport(templeId, date, IST.getId(), total, orderCount, offerings);
    }
}
