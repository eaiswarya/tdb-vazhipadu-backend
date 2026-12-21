package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Proves the common counter searches use the V2 indexes instead of scanning the temple's orders.
 * <p>
 * The SQL is exactly what Hibernate sends for the search Specification (captured with
 * {@code logging.level.org.hibernate.SQL=DEBUG}): every column, bound parameters, id DESC, fetch first n rows.
 * H2 plans by cost, so the table is first filled with a realistic spread (many orders per temple, many phones
 * and dates) and analysed; on an empty table every index looks equally cheap and the plan proves nothing.
 */
@SpringBootTest
class OrderSearchIndexTest {

    private static final String SELECT = "select o1_0.id,o1_0.booking_date,o1_0.devotee_name,o1_0.devotee_phone,"
            + "o1_0.nakshatra,o1_0.placed_at,o1_0.status,o1_0.temple_id,o1_0.total_amount from orders o1_0 ";
    private static final LocalDate FIRST_DAY = LocalDate.of(2030, 1, 1);

    @Autowired
    JdbcTemplate jdbc;

    private long templeId;

    @BeforeEach
    void fillTableWithManyOrdersForOneTemple() {
        jdbc.update("insert into temple (name) values ('Index test temple')");
        templeId = jdbc.queryForObject("select max(id) from temple", Long.class);
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            rows.add(new Object[] {templeId, FIRST_DAY.plusDays(i % 50), "Devotee", "9" + String.format("%09d", i % 500),
                    "ASHWINI", "CONFIRMED", 30, Timestamp.from(Instant.parse("2030-01-01T00:00:00Z"))});
        }
        jdbc.batchUpdate("insert into orders (temple_id, booking_date, devotee_name, devotee_phone, nakshatra, status, "
                + "total_amount, placed_at) values (?, ?, ?, ?, ?, ?, ?, ?)", rows);
        jdbc.execute("ANALYZE TABLE orders");
    }

    @AfterEach
    void removeTestOrders() {
        jdbc.update("delete from orders where temple_id = ?", templeId);
        jdbc.update("delete from temple where id = ?", templeId);
    }

    private String plan(String sql, Object... params) {
        return jdbc.queryForObject("EXPLAIN " + sql, String.class, params);
    }

    @Test
    void phoneSearchUsesTheTemplePhoneIndex() {
        String plan = plan(SELECT + "where o1_0.temple_id=? and o1_0.devotee_phone=? "
                + "order by o1_0.id desc fetch first ? rows only", templeId, "9000000007", 21);

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_PHONE");
    }

    @Test
    void dateAndStatusSearchUsesTheTempleDateStatusIndex() {
        String plan = plan(SELECT + "where o1_0.temple_id=? and o1_0.booking_date=? "
                + "and o1_0.status=? and o1_0.id<? order by o1_0.id desc fetch first ? rows only",
                templeId, FIRST_DAY, "CONFIRMED", Long.MAX_VALUE, 21);

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_DATE_STATUS");
    }
}
