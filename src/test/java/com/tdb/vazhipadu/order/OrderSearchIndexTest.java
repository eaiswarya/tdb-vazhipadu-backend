package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Proves the common counter searches use the V2 indexes instead of scanning the table. The SQL has the same
 * shape Hibernate sends for the search Specification (bound parameters, id DESC, fetch first n rows).
 */
@SpringBootTest
class OrderSearchIndexTest {

    @Autowired
    JdbcTemplate jdbc;

    private String plan(String sql, Object... params) {
        return jdbc.queryForObject("EXPLAIN " + sql, String.class, params);
    }

    @Test
    void phoneSearchUsesTheTemplePhoneIndex() {
        String plan = plan("select o1_0.id from orders o1_0 where o1_0.temple_id=? and o1_0.devotee_phone=? "
                + "order by o1_0.id desc fetch first ? rows only", 1L, "9876543210", 21);

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_PHONE");
    }

    @Test
    void dateAndStatusSearchUsesTheTempleDateStatusIndex() {
        String plan = plan("select o1_0.id from orders o1_0 where o1_0.temple_id=? and o1_0.booking_date=? "
                + "and o1_0.status=? and o1_0.id<? order by o1_0.id desc fetch first ? rows only",
                1L, LocalDate.of(2030, 1, 1), "CONFIRMED", 1000L, 21);

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_DATE_STATUS");
    }
}
