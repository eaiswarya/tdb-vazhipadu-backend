package com.tdb.vazhipadu.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.tdb.vazhipadu.ApiTestSupport;

class DailyLimitApiTest extends ApiTestSupport {

    private static final String DAY_1 = LocalDate.now(OrderService.IST).plusDays(1).toString();
    private static final String DAY_2 = LocalDate.now(OrderService.IST).plusDays(2).toString();
    private static final String PHONE = "9876543210";

    private long templeId;

    @BeforeEach
    void temple() throws Exception {
        templeId = createTemple("Thrissur Vadakkunnathan");
    }

    private String order(long offeringId, int quantity, String date) {
        return """
                {"templeId":%d,"bookingDate":"%s","devoteeName":"Devotee","devoteePhone":"%s","nakshatra":"ASHWINI",
                 "items":[{"offeringId":%d,"quantity":%d}]}""".formatted(templeId, date, PHONE, offeringId, quantity);
    }

    @Test
    void withLimit5And4BookedAnOrderFor2IsRejectedAndAnOrderFor1Succeeds() throws Exception {
        long pooja = createOffering(templeId, "Udayasthamana Pooja", "5000", true, 5);
        placeOrder(templeId, pooja, 4, DAY_1, PHONE);

        postJson("/api/orders", order(pooja, 2, DAY_1))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"))
                .andExpect(jsonPath("$.detail").value("Offering %d has 1 of 5 left on %s".formatted(pooja, DAY_1)));

        postJson("/api/orders", order(pooja, 1, DAY_1)).andExpect(status().isCreated());
    }

    @Test
    void limitIsPerBookingDate() throws Exception {
        long pooja = createOffering(templeId, "Udayasthamana Pooja", "5000", true, 5);
        placeOrder(templeId, pooja, 5, DAY_1, PHONE);

        postJson("/api/orders", order(pooja, 1, DAY_1)).andExpect(status().isConflict());
        postJson("/api/orders", order(pooja, 5, DAY_2)).andExpect(status().isCreated());
    }

    @Test
    void singleOrderAboveTheLimitIsRejected() throws Exception {
        long pooja = createOffering(templeId, "Udayasthamana Pooja", "5000", true, 5);

        postJson("/api/orders", order(pooja, 6, DAY_1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"));
    }

    @Test
    void rejectedMultiOfferingOrderBooksNothing() throws Exception {
        long limited = createOffering(templeId, "Udayasthamana Pooja", "5000", true, 1);
        long unlimited = createOffering(templeId, "Pushpanjali", "30", true);
        placeOrder(templeId, limited, 1, DAY_1, PHONE);
        String both = """
                {"templeId":%d,"bookingDate":"%s","devoteeName":"Devotee","devoteePhone":"%s","nakshatra":"ASHWINI",
                 "items":[{"offeringId":%d,"quantity":1},{"offeringId":%d,"quantity":1}]}"""
                .formatted(templeId, DAY_1, PHONE, unlimited, limited);

        postJson("/api/orders", both).andExpect(status().isConflict());

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/temples/" + templeId + "/orders"))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void offeringWithoutLimitIsUnlimited() throws Exception {
        long pushpanjali = createOffering(templeId, "Pushpanjali", "30", true);

        postJson("/api/orders", order(pushpanjali, 100, DAY_1)).andExpect(status().isCreated());
        postJson("/api/orders", order(pushpanjali, 100, DAY_1)).andExpect(status().isCreated());
    }

    @Test
    void limitCanBeSetAndClearedOnUpdate() throws Exception {
        long archana = createOffering(templeId, "Archana", "50", true);

        mvc.perform(put("/api/offerings/" + archana).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":50,\"active\":true,\"dailyLimit\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimit").value(1));
        placeOrder(templeId, archana, 1, DAY_1, PHONE);
        postJson("/api/orders", order(archana, 1, DAY_1)).andExpect(status().isConflict());

        mvc.perform(put("/api/offerings/" + archana).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":50,\"active\":true}"))
                .andExpect(jsonPath("$.dailyLimit").doesNotExist());
        postJson("/api/orders", order(archana, 1, DAY_1)).andExpect(status().isCreated());
    }

    @Test
    void zeroLimitIsRejected() throws Exception {
        postJson("/api/temples/" + templeId + "/offerings",
                "{\"name\":\"Archana\",\"price\":50,\"active\":true,\"dailyLimit\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("dailyLimit"));
    }
}
