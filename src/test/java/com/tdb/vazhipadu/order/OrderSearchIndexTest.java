package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Proves the common counter searches use the V2 indexes instead of scanning the table. The SQL is exactly what
 * Hibernate sends for the search Specification (captured with {@code logging.level.org.hibernate.SQL=DEBUG}):
 * every column selected, bound parameters, id DESC, fetch first n rows. Selecting only {@code id} would not be a
 * valid proof, because the index alone covers that query.
 */
@SpringBootTest
class OrderSearchIndexTest {

    private static final String SELECT = "select o1_0.id,o1_0.booking_date,o1_0.devotee_name,o1_0.devotee_phone,"
            + "o1_0.nakshatra,o1_0.placed_at,o1_0.status,o1_0.temple_id,o1_0.total_amount from orders o1_0 ";

    @Autowired
    JdbcTemplate jdbc;

    private String plan(String sql, Object... params) {
        return jdbc.queryForObject("EXPLAIN " + sql, String.class, params);
    }

    @Test
    void phoneSearchUsesTheTemplePhoneIndex() {
        String plan = plan(SELECT + "where o1_0.temple_id=? and o1_0.devotee_phone=? "
                + "order by o1_0.id desc fetch first ? rows only", 1L, "9876543210", 21);

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_PHONE");
    }

    @Test
    void dateAndStatusSearchUsesTheTempleDateStatusIndex() {
        String plan = plan(SELECT + "where o1_0.temple_id=? and o1_0.booking_date=? "
                + "and o1_0.status=? and o1_0.id<? order by o1_0.id desc fetch first ? rows only",
                1L, LocalDate.of(2030, 1, 1), "CONFIRMED", 1000L, 21);

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_DATE_STATUS");
    }
}
