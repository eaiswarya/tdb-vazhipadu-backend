package com.tdb.vazhipadu.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.tdb.vazhipadu.ApiTestSupport;

class CancellationApiTest extends ApiTestSupport {

    private static final String DAY_1 = LocalDate.now(OrderService.IST).plusDays(1).toString();
    private static final String PHONE = "9876543210";

    private long templeId;
    private long poojaId;

    @BeforeEach
    void offeringWithLimitOfFive() throws Exception {
        templeId = createTemple("Aranmula");
        poojaId = createOffering(templeId, "Udayasthamana Pooja", "5000", true, 5);
    }

    private String orderFor(int quantity) {
        return """
                {"templeId":%d,"bookingDate":"%s","devoteeName":"Devotee","devoteePhone":"%s","nakshatra":"ASHWINI",
                 "items":[{"offeringId":%d,"quantity":%d}]}""".formatted(templeId, DAY_1, PHONE, poojaId, quantity);
    }

    @Test
    void cancellingAnOrderMarksItCancelledAndFreesItsDailyLimit() throws Exception {
        long orderId = placeOrder(templeId, poojaId, 5, DAY_1, PHONE);
        postJson("/api/orders", orderFor(1)).andExpect(status().isConflict());

        mvc.perform(post("/api/orders/" + orderId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty());

        postJson("/api/orders", orderFor(5)).andExpect(status().isCreated());
    }

    @Test
    void cancellingTwiceIsRejected() throws Exception {
        long orderId = placeOrder(templeId, poojaId, 1, DAY_1, PHONE);
        mvc.perform(post("/api/orders/" + orderId + "/cancel")).andExpect(status().isOk());

        mvc.perform(post("/api/orders/" + orderId + "/cancel"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_CANCELLED"));
    }

    @Test
    void cancellingUnknownOrderIs404() throws Exception {
        mvc.perform(post("/api/orders/999999/cancel"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void cancelledOrdersCanBeFoundWithTheStatusFilter() throws Exception {
        long cancelled = placeOrder(templeId, poojaId, 1, DAY_1, PHONE);
        placeOrder(templeId, poojaId, 1, DAY_1, PHONE);
        mvc.perform(post("/api/orders/" + cancelled + "/cancel")).andExpect(status().isOk());

        mvc.perform(get("/api/temples/" + templeId + "/orders?status=CANCELLED"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(cancelled));
    }
}
