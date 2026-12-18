package com.tdb.vazhipadu.report;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CollectionReportController {

    private final CollectionReportService service;

    public CollectionReportController(CollectionReportService service) {
        this.service = service;
    }

    /** {@code date} is an IST calendar date (YYYY-MM-DD). */
    @GetMapping("/api/temples/{templeId}/reports/daily-collection")
    public DailyCollectionReport dailyCollection(@PathVariable Long templeId,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.dailyCollection(templeId, date);
    }
}
