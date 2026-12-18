package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleRepository;

/**
 * Deliberately NOT @Transactional: each order must commit in its own transaction on its own connection,
 * exactly like simultaneous online and counter requests. A test transaction would hide the race.
 */
@SpringBootTest
class DailyLimitConcurrencyTest {

    private static final LocalDate DAY = LocalDate.of(2099, 1, 15);

    @Autowired
    OrderService orderService;
    @Autowired
    OrderLineRepository orderLines;
    @Autowired
    TempleRepository temples;
    @Autowired
    OfferingRepository offerings;
    @Autowired
    JdbcTemplate jdbc;

    long templeId;
    long offeringId;

    @BeforeEach
    void seed() {
        templeId = temples.save(new Temple("Concurrency Temple")).getId();
        offeringId = offerings.save(
                new Offering(templeId, "Udayasthamana Pooja", new BigDecimal("5000.00"), true, 5)).getId();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from order_line where order_id in (select id from orders where temple_id = ?)", templeId);
        jdbc.update("delete from orders where temple_id = ?", templeId);
        jdbc.update("delete from offering where temple_id = ?", templeId);
        jdbc.update("delete from temple where id = ?", templeId);
    }

    @RepeatedTest(3)
    void twentySimultaneousOrdersOfOne_limit5_exactly5Succeed() throws Exception {
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();   // release all 20 at the same instant
                try {
                    orderService.place(templeId, DailyLimitTest.request(offeringId, 1, DAY));
                    succeeded.incrementAndGet();
                } catch (BusinessRuleException e) {
                    rejected.incrementAndGet();
                }
                return null;
            }));
        }
        ready.await();
        go.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);   // rethrows anything unexpected (e.g. lock timeout)
        }
        pool.shutdown();

        assertThat(succeeded.get()).isEqualTo(5);
        assertThat(rejected.get()).isEqualTo(15);
        assertThat(orderLines.bookedQuantity(templeId, offeringId, DAY)).isEqualTo(5);
    }
}
