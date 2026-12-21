package com.tdb.vazhipadu.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.fasterxml.jackson.databind.JsonNode;
import com.tdb.vazhipadu.ApiTestSupport;

/** The clock is fixed per test so placement times (and so the IST day of each order) are deterministic. */
class CollectionReportApiTest extends ApiTestSupport {

    /** 2026-01-15T18:45Z is 00:15 IST on 16 January. */
    private static final Instant JAN_16_0015_IST = Instant.parse("2026-01-15T18:45:00Z");
    /** 2026-01-15T18:29Z is 23:59 IST on 15 January. */
    private static final Instant JAN_15_2359_IST = Instant.parse("2026-01-15T18:29:00Z");
    private static final String BOOKING_DATE = "2026-01-20";
    private static final String PHONE = "9876543210";

    @MockitoBean
    Clock clock;

    private long templeId;

    @BeforeEach
    void temple() throws Exception {
        when(clock.instant()).thenReturn(JAN_16_0015_IST);
        templeId = createTemple("Chengannur");
    }

    private JsonNode report(String date) throws Exception {
        String body = mvc.perform(get("/api/temples/" + templeId + "/collections?date=" + date))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    @Test
    void orderPlacedAt0015IstIsCountedOnThatDate() throws Exception {
        long archana = createOffering(templeId, "Archana", "50", true);
        placeOrder(templeId, archana, 1, BOOKING_DATE, PHONE);       // placed 00:15 IST, 16 Jan (still 15 Jan in UTC)

        assertThat(report("2026-01-16").get("totalAmount").decimalValue()).isEqualByComparingTo("50.00");
        assertThat(report("2026-01-15").get("offerings").isEmpty()).isTrue();
    }

    @Test
    void orderPlacedAt2359IstIsCountedOnThePreviousDate() throws Exception {
        long archana = createOffering(templeId, "Archana", "50", true);
        when(clock.instant()).thenReturn(JAN_15_2359_IST);
        placeOrder(templeId, archana, 1, BOOKING_DATE, PHONE);

        assertThat(report("2026-01-15").get("totalAmount").decimalValue()).isEqualByComparingTo("50.00");
        assertThat(report("2026-01-16").get("offerings").isEmpty()).isTrue();
    }

    @Test
    void cancelledOrderIsNotCountedInTheReport() throws Exception {
        long archana = createOffering(templeId, "Archana", "50", true);
        placeOrder(templeId, archana, 2, BOOKING_DATE, PHONE);
        long cancelled = placeOrder(templeId, archana, 3, BOOKING_DATE, PHONE);
        mvc.perform(post("/api/orders/" + cancelled + "/cancel")).andExpect(status().isOk());

        JsonNode report = report("2026-01-16");

        assertThat(report.get("offerings").get(0).get("quantity").asLong()).isEqualTo(2);
        assertThat(report.get("totalAmount").decimalValue()).isEqualByComparingTo("100.00");
    }

    @Test
    void reportTotalEqualsTheSumOfItsOfferingsTotalsToThePaisa() throws Exception {
        long ghee = createOffering(templeId, "Ghee Vilakku", "10.10", true);
        long thiri = createOffering(templeId, "Thiri", "0.20", true);
        placeOrder(templeId, ghee, 3, BOOKING_DATE, PHONE);          // 30.30
        placeOrder(templeId, thiri, 1, BOOKING_DATE, PHONE);         // 0.20
        placeOrder(templeId, thiri, 2, BOOKING_DATE, PHONE);         // 0.40

        JsonNode report = report("2026-01-16");

        BigDecimal sumOfOfferings = BigDecimal.ZERO;
        for (JsonNode row : report.get("offerings")) {
            sumOfOfferings = sumOfOfferings.add(row.get("amount").decimalValue());
        }
        assertThat(report.get("offerings").get(0).get("offeringName").asText()).isEqualTo("Ghee Vilakku");
        assertThat(report.get("offerings").get(0).get("amount").decimalValue()).isEqualByComparingTo("30.30");
        assertThat(report.get("offerings").get(1).get("quantity").asLong()).isEqualTo(3);
        assertThat(report.get("offerings").get(1).get("amount").decimalValue()).isEqualByComparingTo("0.60");
        assertThat(report.get("totalAmount").decimalValue()).isEqualByComparingTo("30.90")
                .isEqualByComparingTo(sumOfOfferings);
    }

    @Test
    void laterPriceChangeDoesNotChangeAPastReport() throws Exception {
        long archana = createOffering(templeId, "Archana", "50", true);
        placeOrder(templeId, archana, 1, BOOKING_DATE, PHONE);
        mvc.perform(put("/api/offerings/" + archana)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Archana\",\"price\":99,\"active\":true}"));

        assertThat(report("2026-01-16").get("totalAmount").decimalValue()).isEqualByComparingTo("50.00");
    }

    @Test
    void otherTemplesOrdersAreNotCounted() throws Exception {
        long otherTemple = createTemple("Thiruvarppu");
        long otherOffering = createOffering(otherTemple, "Archana", "50", true);
        placeOrder(otherTemple, otherOffering, 1, BOOKING_DATE, PHONE);

        JsonNode report = report("2026-01-16");

        assertThat(report.get("offerings").isEmpty()).isTrue();
        assertThat(report.get("totalAmount").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(report.get("timeZone").asText()).isEqualTo("Asia/Kolkata");
    }

    @Test
    void missingDateIsRejectedNamingTheParameter() throws Exception {
        mvc.perform(get("/api/temples/" + templeId + "/collections"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("date"));
    }

    @Test
    void unknownTempleIs404() throws Exception {
        mvc.perform(get("/api/temples/999999/collections?date=2026-01-16"))
                .andExpect(status().isNotFound());
    }
}
