package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderSearchApiTest {

    private static final LocalDate DAY = LocalDate.of(2099, 1, 15);
    private static final String DEVOTEE_A = "9876543210";
    private static final String DEVOTEE_B = "9123456789";

    @Autowired
    MockMvc mvc;
    @Autowired
    TempleRepository temples;
    @Autowired
    OfferingRepository offerings;
    @Autowired
    OrderRepository orders;
    @Autowired
    JdbcTemplate jdbc;

    long templeId;
    long offeringId;

    @BeforeEach
    void seed() {
        templeId = temples.save(new Temple("Sree Padmanabha")).getId();
        offeringId = offerings.save(new Offering(templeId, "Pushpanjali", new BigDecimal("30.00"), true)).getId();
    }

    @Test
    void searchByPhone_returnsOnlyThatDevoteesOrders() throws Exception {
        long a1 = order(DEVOTEE_A, DAY);
        order(DEVOTEE_B, DAY);
        long a2 = order(DEVOTEE_A, DAY.plusDays(1));
        long otherTemple = temples.save(new Temple("Guruvayur")).getId();
        order(otherTemple, DEVOTEE_A, DAY);   // same devotee at another temple must not leak in

        mvc.perform(get("/api/temples/{t}/orders", templeId).param("phone", DEVOTEE_A))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[*].devoteePhone", everyItem(is(DEVOTEE_A))))
                .andExpect(jsonPath("$.items[0].id").value(a2))   // newest first
                .andExpect(jsonPath("$.items[1].id").value(a1))
                .andExpect(jsonPath("$.nextCursor").doesNotExist());
    }

    @Test
    void page2_continuesPage1_withNoRepeatsOrGaps() throws Exception {
        List<Long> expected = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            expected.add(0, order(DEVOTEE_A, DAY));   // newest first
        }

        String page1 = mvc.perform(get("/api/temples/{t}/orders", templeId).param("size", "2"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number cursor = JsonPath.read(page1, "$.nextCursor");

        order(DEVOTEE_B, DAY);   // a new order arriving between page requests must not shift page 2

        String page2 = mvc.perform(get("/api/temples/{t}/orders", templeId).param("size", "2")
                        .param("cursor", cursor.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number cursor2 = JsonPath.read(page2, "$.nextCursor");

        String page3 = mvc.perform(get("/api/temples/{t}/orders", templeId).param("size", "2")
                        .param("cursor", cursor2.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextCursor").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        List<Long> seen = new ArrayList<>();
        for (String page : List.of(page1, page2, page3)) {
            List<Number> ids = JsonPath.read(page, "$.items[*].id");
            ids.forEach(id -> seen.add(id.longValue()));
        }
        assertThat(seen).containsExactlyElementsOf(expected);   // same order, no repeats, no gaps
    }

    @Test
    void filterByDateAndStatus_returnsMatchingOrders() throws Exception {
        long onDay = order(DEVOTEE_A, DAY);
        order(DEVOTEE_A, DAY.plusDays(1));

        mvc.perform(get("/api/temples/{t}/orders", templeId)
                        .param("date", DAY.toString()).param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(onDay));
    }

    @Test
    void invalidSearchParams_areRejectedWithProblemJson() throws Exception {
        mvc.perform(get("/api/temples/{t}/orders", templeId).param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/temples/{t}/orders", templeId).param("status", "LOST"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void searchForUnknownTemple_isNotFound() throws Exception {
        mvc.perform(get("/api/temples/{t}/orders", 999_999))
                .andExpect(status().isNotFound());
    }

    /* The SQL below is the shape Hibernate sends for these searches (bound parameters, not literals). */

    @Test
    void phoneSearch_usesPhoneIndex() {
        String plan = jdbc.queryForObject("EXPLAIN select o1_0.id from orders o1_0 where o1_0.temple_id=? "
                        + "and o1_0.devotee_phone=? and o1_0.id<? order by o1_0.id desc fetch first ? rows only",
                String.class, 1L, DEVOTEE_A, 100L, 21);
        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_PHONE");
    }

    @Test
    void dateAndStatusSearch_usesDateStatusIndex() {
        String plan = jdbc.queryForObject("EXPLAIN select o1_0.id from orders o1_0 where o1_0.temple_id=? "
                        + "and o1_0.booking_date=? and o1_0.status=? order by o1_0.id desc fetch first ? rows only",
                String.class, 1L, DAY, "CONFIRMED", 21);
        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_DATE_STATUS");
    }

    private long order(String phone, LocalDate date) {
        return order(templeId, phone, date);
    }

    private long order(long temple, String phone, LocalDate date) {
        TempleOrder o = new TempleOrder(temple, "Devotee", phone, Nakshatra.ROHINI, date, Instant.now());
        o.addLine(offeringId, new BigDecimal("30.00"), 1);
        return orders.save(o).getId();
    }
}
