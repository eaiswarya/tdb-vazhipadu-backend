package com.tdb.vazhipadu.order;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderApiTest {

    private static final String FUTURE_DATE = "2099-01-15";

    @Autowired
    MockMvc mvc;

    long templeId;
    long pushpanjali;
    long archana;

    @BeforeEach
    void seedCatalogue() throws Exception {
        templeId = createTemple("Sree Padmanabha");
        pushpanjali = createOffering(templeId, "Pushpanjali", "30.00", true);
        archana = createOffering(templeId, "Archana", "50.00", true);
    }

    @Test
    void orderTotal_twoPushpanjaliAt30_oneArchanaAt50_is110() throws Exception {
        // totalAmount sent by the client must be ignored
        String body = placeOrder(templeId, """
                {"devoteeName":"Anand","devoteePhone":"9876543210","nakshatra":"ROHINI","bookingDate":"%s",
                 "totalAmount":1,
                 "items":[{"offeringId":%d,"quantity":2},{"offeringId":%d,"quantity":1}]}"""
                .formatted(FUTURE_DATE, pushpanjali, archana))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(110.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn().getResponse().getContentAsString();
        long orderId = ((Number) JsonPath.read(body, "$.id")).longValue();

        mvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(110.00))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].lineTotal").value(60.00))
                .andExpect(jsonPath("$.nakshatra").value("ROHINI"));
    }

    @Test
    void orderForInactiveOffering_isRejected() throws Exception {
        long udayasthamana = createOffering(templeId, "Udayasthamana Pooja", "5000.00", false);

        placeOrder(templeId, validOrder(udayasthamana, 1))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("OFFERING_INACTIVE"));
    }

    @Test
    void invalidOrder_returnsFieldErrorsInProblemJson() throws Exception {
        placeOrder(templeId, """
                {"devoteeName":"","devoteePhone":"12345","nakshatra":"ROHINI","bookingDate":"%s",
                 "items":[{"offeringId":%d,"quantity":0}]}""".formatted(FUTURE_DATE, pushpanjali))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItems("devoteeName", "devoteePhone", "items[0].quantity")));
    }

    @Test
    void emptyItems_isRejected() throws Exception {
        placeOrder(templeId, """
                {"devoteeName":"Anand","devoteePhone":"9876543210","nakshatra":"ROHINI","bookingDate":"%s","items":[]}"""
                .formatted(FUTURE_DATE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items"));
    }

    @Test
    void unknownNakshatra_isRejectedWithProblemJson() throws Exception {
        placeOrder(templeId, validOrder(pushpanjali, 1).replace("ROHINI", "PLUTO"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void pastBookingDate_isRejected() throws Exception {
        placeOrder(templeId, validOrder(pushpanjali, 1).replace(FUTURE_DATE, "2020-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("bookingDate must be today or later (IST)"));
    }

    @Test
    void sameOfferingTwiceInOneOrder_isRejected() throws Exception {
        placeOrder(templeId, """
                {"devoteeName":"Anand","devoteePhone":"9876543210","nakshatra":"ROHINI","bookingDate":"%s",
                 "items":[{"offeringId":%d,"quantity":1},{"offeringId":%d,"quantity":1}]}"""
                .formatted(FUTURE_DATE, pushpanjali, pushpanjali))
                .andExpect(status().isBadRequest());
    }

    @Test
    void offeringOfAnotherTemple_isRejected() throws Exception {
        long otherTemple = createTemple("Guruvayur");
        long otherOffering = createOffering(otherTemple, "Pushpanjali", "30.00", true);

        placeOrder(templeId, validOrder(otherOffering, 1))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownOrder_isNotFound() throws Exception {
        mvc.perform(get("/api/orders/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private String validOrder(long offeringId, int quantity) {
        return """
                {"devoteeName":"Anand","devoteePhone":"9876543210","nakshatra":"ROHINI","bookingDate":"%s",
                 "items":[{"offeringId":%d,"quantity":%d}]}""".formatted(FUTURE_DATE, offeringId, quantity);
    }

    private ResultActions placeOrder(long temple, String json) throws Exception {
        return mvc.perform(post("/api/temples/{t}/orders", temple).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createTemple(String name) throws Exception {
        String body = mvc.perform(post("/api/temples").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long createOffering(long temple, String name, String price, boolean active) throws Exception {
        String body = mvc.perform(post("/api/temples/{t}/offerings", temple).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"price\":%s,\"active\":%s}".formatted(name, price, active)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
