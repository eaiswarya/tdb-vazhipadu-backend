package com.tdb.vazhipadu.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.order.Nakshatra;
import com.tdb.vazhipadu.order.OrderDtos.OrderItemRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderRequest;
import com.tdb.vazhipadu.order.OrderRepository;
import com.tdb.vazhipadu.order.OrderService;
import com.tdb.vazhipadu.order.OrderStatus;
import com.tdb.vazhipadu.order.TempleOrder;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CancellationAndCollectionTest {

    private static final LocalDate BOOKING = LocalDate.of(2099, 1, 20);
    private static final LocalDate JAN_15 = LocalDate.of(2026, 1, 15);
    private static final LocalDate JAN_16 = LocalDate.of(2026, 1, 16);
    /** 2026-01-16 00:15 IST (IST = UTC+05:30). Its UTC date is still the 15th. */
    private static final Instant JAN_16_0015_IST = Instant.parse("2026-01-15T18:45:00Z");
    /** 2026-01-15 23:45 IST. */
    private static final Instant JAN_15_2345_IST = Instant.parse("2026-01-15T18:15:00Z");

    @Autowired
    MockMvc mvc;
    @Autowired
    OrderService orderService;
    @Autowired
    CollectionReportService reportService;
    @Autowired
    OrderRepository orders;
    @Autowired
    TempleRepository temples;
    @Autowired
    OfferingRepository offerings;
    @Autowired
    Clock clock;

    long templeId;
    Offering pushpanjali;
    Offering archana;

    @BeforeEach
    void seed() {
        templeId = temples.save(new Temple("Sree Padmanabha")).getId();
        pushpanjali = offerings.save(new Offering(templeId, "Pushpanjali", new BigDecimal("30.00"), true));
        archana = offerings.save(new Offering(templeId, "Archana", new BigDecimal("50.00"), true));
    }

    @Test
    void cancelledOrder_notInReport_andFreesDailyLimit() {
        Offering limited = offerings.save(new Offering(templeId, "Udayasthamana", new BigDecimal("5000.00"), true, 1));
        long first = orderService.place(templeId, request(limited.getId(), 1)).id();
        assertThatThrownBy(() -> orderService.place(templeId, request(limited.getId(), 1)))
                .isInstanceOf(BusinessRuleException.class);   // limit of 1 is used up

        orderService.cancel(first);

        orderService.place(templeId, request(limited.getId(), 1));   // slot is free again
        LocalDate today = LocalDate.ofInstant(clock.instant(), CollectionReportService.IST);   // same clock as placedAt
        DailyCollectionReport report = reportService.dailyCollection(templeId, today);
        assertThat(report.orderCount()).isEqualTo(1);                // the cancelled order is not counted
        assertThat(report.totalAmount()).isEqualByComparingTo("5000.00");
    }

    @Test
    void cancelledOrder_isExcludedFromItsPlacementDaysReport() {
        placedAt(JAN_15_2345_IST, pushpanjali, 2);
        TempleOrder cancelled = placedAt(JAN_15_2345_IST, archana, 1);

        orderService.cancel(cancelled.getId());

        DailyCollectionReport report = reportService.dailyCollection(templeId, JAN_15);
        assertThat(report.totalAmount()).isEqualByComparingTo("60.00");
        assertThat(report.offerings()).extracting(OfferingCollection::offeringName).containsExactly("Pushpanjali");
    }

    @Test
    void orderPlacedAt0015Ist_countedOnThatDate() {
        placedAt(JAN_16_0015_IST, pushpanjali, 1);   // UTC date is Jan 15, IST date is Jan 16
        placedAt(JAN_15_2345_IST, archana, 1);

        assertThat(reportService.dailyCollection(templeId, JAN_16).offerings())
                .extracting(OfferingCollection::offeringName).containsExactly("Pushpanjali");
        assertThat(reportService.dailyCollection(templeId, JAN_15).offerings())
                .extracting(OfferingCollection::offeringName).containsExactly("Archana");
    }

    @Test
    void reportTotal_equalsSumOfOfferingTotals_toThePaisa() {
        Offering odd = offerings.save(new Offering(templeId, "Neyvilakku", new BigDecimal("33.33"), true));
        Offering tiny = offerings.save(new Offering(templeId, "Thiri", new BigDecimal("0.01"), true));
        placedAt(JAN_15_2345_IST, odd, 3);        // 99.99
        placedAt(JAN_15_2345_IST, odd, 1);        // 33.33
        placedAt(JAN_15_2345_IST, tiny, 7);       //  0.07
        placedAt(JAN_15_2345_IST, pushpanjali, 2);   // 60.00

        DailyCollectionReport report = reportService.dailyCollection(templeId, JAN_15);

        BigDecimal sumOfOfferings = report.offerings().stream()
                .map(OfferingCollection::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(report.totalAmount()).isEqualTo(new BigDecimal("193.39"));   // scale 2, exact
        assertThat(report.totalAmount()).isEqualByComparingTo(sumOfOfferings);
        assertThat(report.orderCount()).isEqualTo(4);
        assertThat(report.offerings()).extracting(OfferingCollection::quantity).containsExactly(2L, 4L, 7L);
    }

    @Test
    void cancelTwice_isConflict_andReportEndpointReturnsJson() throws Exception {
        long id = orderService.place(templeId, request(pushpanjali.getId(), 1)).id();

        mvc.perform(post("/api/orders/{id}/cancel", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").exists());
        mvc.perform(post("/api/orders/{id}/cancel", id))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_CANCELLED"));

        mvc.perform(get("/api/temples/{t}/reports/daily-collection", templeId).param("date", "2026-01-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.totalAmount").value(0));
    }

    @Test
    void cancelPerformedOrder_isConflict() {
        TempleOrder past = new TempleOrder(templeId, "Anand", "9876543210", Nakshatra.ROHINI,
                LocalDate.of(2020, 1, 1), Instant.parse("2019-12-31T10:00:00Z"));
        past.addLine(pushpanjali.getId(), pushpanjali.getPrice(), 1);
        long id = orders.save(past).getId();

        assertThatThrownBy(() -> orderService.cancel(id))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).code()).isEqualTo("ORDER_ALREADY_PERFORMED");
        assertThat(orders.findById(id)).get().extracting(TempleOrder::getStatus).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void unknownOrder_cancel_isNotFound_andReportWithoutDate_isBadRequest() throws Exception {
        mvc.perform(post("/api/orders/{id}/cancel", 999_999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/temples/{t}/reports/daily-collection", templeId))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    /** Order with an explicit placement instant, to test IST day boundaries without touching the clock. */
    private TempleOrder placedAt(Instant placedAt, Offering offering, int quantity) {
        TempleOrder o = new TempleOrder(templeId, "Anand", "9876543210", Nakshatra.ROHINI, BOOKING, placedAt);
        o.addLine(offering.getId(), offering.getPrice(), quantity);
        return orders.save(o);
    }

    private static OrderRequest request(long offeringId, int quantity) {
        return new OrderRequest("Anand", "9876543210", Nakshatra.ROHINI, BOOKING,
                List.of(new OrderItemRequest(offeringId, quantity)));
    }
}
