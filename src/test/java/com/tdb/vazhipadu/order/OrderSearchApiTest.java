package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.fasterxml.jackson.databind.JsonNode;
import com.tdb.vazhipadu.ApiTestSupport;

class OrderSearchApiTest extends ApiTestSupport {

    private static final String DAY_1 = LocalDate.now(OrderService.IST).plusDays(1).toString();
    private static final String DAY_2 = LocalDate.now(OrderService.IST).plusDays(2).toString();
    private static final String RAMAN = "9876543210";
    private static final String SITA = "9123456789";

    private long templeId;
    private long offeringId;

    @BeforeEach
    void catalogue() throws Exception {
        templeId = createTemple("Kodungallur");
        offeringId = createOffering(templeId, "Pushpanjali", "30", true);
    }

    private JsonNode search(String query) throws Exception {
        String body = mvc.perform(get("/api/temples/" + templeId + "/orders" + query))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private static List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }

    @Test
    void searchingByPhoneReturnsOnlyThatDevoteesOrders() throws Exception {
        long raman1 = placeOrder(templeId, offeringId, 1, DAY_1, RAMAN);
        placeOrder(templeId, offeringId, 1, DAY_1, SITA);
        long raman2 = placeOrder(templeId, offeringId, 2, DAY_2, RAMAN);

        JsonNode page = search("?phone=" + RAMAN);

        assertThat(ids(page)).containsExactly(raman2, raman1);
        page.get("items").forEach(item -> assertThat(item.get("devoteePhone").asText()).isEqualTo(RAMAN));
    }

    @Test
    void page2ReturnsTheNextResultsWithNoRepeatsOrGaps() throws Exception {
        List<Long> placed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            placed.add(placeOrder(templeId, offeringId, 1, DAY_1, RAMAN));
        }
        List<Long> newestFirst = placed.reversed();

        JsonNode page1 = search("?size=2");
        JsonNode page2 = search("?size=2&cursor=" + page1.get("nextCursor").asLong());
        JsonNode page3 = search("?size=2&cursor=" + page2.get("nextCursor").asLong());

        assertThat(ids(page1)).containsExactlyElementsOf(newestFirst.subList(0, 2));
        assertThat(ids(page2)).containsExactlyElementsOf(newestFirst.subList(2, 4));
        assertThat(ids(page3)).containsExactlyElementsOf(newestFirst.subList(4, 5));
        assertThat(page3.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void anOrderPlacedBetweenPagesDoesNotShiftPage2() throws Exception {
        List<Long> placed = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            placed.add(placeOrder(templeId, offeringId, 1, DAY_1, RAMAN));
        }
        JsonNode page1 = search("?size=2");

        placeOrder(templeId, offeringId, 1, DAY_1, RAMAN);   // a new order arrives at the counter
        JsonNode page2 = search("?size=2&cursor=" + page1.get("nextCursor").asLong());

        assertThat(ids(page2)).containsExactly(placed.get(1), placed.get(0));
    }

    @Test
    void dateAndStatusFiltersReturnOnlyMatchingOrders() throws Exception {
        long day1 = placeOrder(templeId, offeringId, 1, DAY_1, RAMAN);
        placeOrder(templeId, offeringId, 1, DAY_2, SITA);

        assertThat(ids(search("?date=" + DAY_1 + "&status=CONFIRMED"))).containsExactly(day1);
    }

    @Test
    void otherTemplesOrdersAreNotListed() throws Exception {
        long otherTemple = createTemple("Mannarasala");
        long otherOffering = createOffering(otherTemple, "Noorum Palum", "40", true);
        placeOrder(otherTemple, otherOffering, 1, DAY_1, RAMAN);
        long mine = placeOrder(templeId, offeringId, 1, DAY_1, RAMAN);

        assertThat(ids(search(""))).containsExactly(mine);
    }

    @Test
    void emptyResultHasNoNextCursor() throws Exception {
        JsonNode page = search("?phone=" + SITA);

        assertThat(page.get("items").isEmpty()).isTrue();
        assertThat(page.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void sizeOutOfRangeIsRejectedNamingTheParameter() throws Exception {
        mvc.perform(get("/api/temples/" + templeId + "/orders?size=0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("size"));
        mvc.perform(get("/api/temples/" + templeId + "/orders?size=101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownStatusIsRejectedNamingTheParameter() throws Exception {
        mvc.perform(get("/api/temples/" + templeId + "/orders?status=SHIPPED"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    void malformedPhoneIsRejected() throws Exception {
        mvc.perform(get("/api/temples/" + templeId + "/orders?phone=12ab"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("phone"));
    }

    @Test
    void unknownTempleIs404() throws Exception {
        mvc.perform(get("/api/temples/999999/orders"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
