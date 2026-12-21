package com.tdb.vazhipadu.order;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.tdb.vazhipadu.ApiTestSupport;

class OrderApiTest extends ApiTestSupport {

    private static final String TOMORROW = LocalDate.now(OrderService.IST).plusDays(1).toString();

    private long templeId;
    private long pushpanjaliId;
    private long archanaId;

    @BeforeEach
    void catalogue() throws Exception {
        templeId = createTemple("Sree Padmanabhaswamy");
        pushpanjaliId = createOffering(templeId, "Pushpanjali", "30", true);
        archanaId = createOffering(templeId, "Archana", "50", true);
    }

    private static String order(long templeId, String date, String phone, String nakshatra, String items) {
        return """
                {"templeId":%d,"bookingDate":"%s","devoteeName":"Lakshmi","devoteePhone":"%s",
                 "nakshatra":"%s","items":%s}""".formatted(templeId, date, phone, nakshatra, items);
    }

    private String order(String items) {
        return order(templeId, TOMORROW, "9876543210", "ROHINI", items);
    }

    private static String item(long offeringId, int quantity) {
        return "{\"offeringId\":%d,\"quantity\":%d}".formatted(offeringId, quantity);
    }

    @Test
    void orderFor2PushpanjaliAt30And1ArchanaAt50Totals110() throws Exception {
        String items = "[" + item(pushpanjaliId, 2) + "," + item(archanaId, 1) + "]";

        long orderId = idOf(postJson("/api/orders", order(items))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.totalAmount").value(110.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED")));

        mvc.perform(get("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(110.00))
                .andExpect(jsonPath("$.devoteeName").value("Lakshmi"))
                .andExpect(jsonPath("$.nakshatra").value("ROHINI"))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.lines[0].offeringName").value("Pushpanjali"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(30.00))
                .andExpect(jsonPath("$.lines[0].lineTotal").value(60.00));
    }

    @Test
    void orderForInactiveOfferingIsRejected() throws Exception {
        long inactiveId = createOffering(templeId, "Ganapathi Homam", "100", false);

        postJson("/api/orders", order("[" + item(inactiveId, 1) + "]"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("OFFERING_INACTIVE"));
    }

    @Test
    void duplicateLinesForTheSameOfferingAreMerged() throws Exception {
        String items = "[" + item(pushpanjaliId, 1) + "," + item(pushpanjaliId, 2) + "]";

        postJson("/api/orders", order(items))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines.length()").value(1))
                .andExpect(jsonPath("$.lines[0].quantity").value(3))
                .andExpect(jsonPath("$.totalAmount").value(90.00));
    }

    @Test
    void laterPriceChangeDoesNotAlterAPlacedOrder() throws Exception {
        long orderId = idOf(postJson("/api/orders", order("[" + item(archanaId, 1) + "]")));
        mvc.perform(put("/api/offerings/" + archanaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Archana\",\"price\":75,\"active\":true}"));

        mvc.perform(get("/api/orders/" + orderId))
                .andExpect(jsonPath("$.totalAmount").value(50.00))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(50.00));
    }

    @Test
    void offeringFromAnotherTempleIsRejected() throws Exception {
        long otherTemple = createTemple("Attukal");
        long foreignOffering = createOffering(otherTemple, "Pongala", "20", true);

        postJson("/api/orders", order("[" + item(foreignOffering, 1) + "]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OFFERING_NOT_IN_TEMPLE"));
    }

    @Test
    void unknownOfferingIs404() throws Exception {
        postJson("/api/orders", order("[" + item(999999, 1) + "]"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Offering 999999 not found"));
    }

    @Test
    void unknownTempleIs404() throws Exception {
        postJson("/api/orders", order(999999, TOMORROW, "9876543210", "ROHINI", "[" + item(pushpanjaliId, 1) + "]"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownOrderIs404() throws Exception {
        mvc.perform(get("/api/orders/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void zeroQuantityIsRejectedNamingTheField() throws Exception {
        postJson("/api/orders", order("[" + item(pushpanjaliId, 0) + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItem("items[0].quantity")));
    }

    @Test
    void emptyItemsAreRejected() throws Exception {
        postJson("/api/orders", order("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("items")));
    }

    @Test
    void invalidPhoneIsRejected() throws Exception {
        postJson("/api/orders", order(templeId, TOMORROW, "12345", "ROHINI", "[" + item(pushpanjaliId, 1) + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("devoteePhone")));
    }

    @Test
    void unknownNakshatraIsRejectedNamingTheField() throws Exception {
        postJson("/api/orders", order(templeId, TOMORROW, "9876543210", "PLUTO", "[" + item(pushpanjaliId, 1) + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("nakshatra"));
    }

    @Test
    void wrongTypeInsideItemsNamesTheIndexedField() throws Exception {
        postJson("/api/orders", order("[{\"offeringId\":1,\"quantity\":\"two\"}]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items[0].quantity"));
    }

    @Test
    void pastBookingDateIsRejected() throws Exception {
        postJson("/api/orders", order(templeId, "2000-01-01", "9876543210", "ROHINI", "[" + item(pushpanjaliId, 1) + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("bookingDate"));
    }

    @Test
    void malformedJsonIsRejected() throws Exception {
        postJson("/api/orders", "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }
}
