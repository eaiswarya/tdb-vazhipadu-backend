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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.offering.OfferingRequest;
import com.tdb.vazhipadu.offering.OfferingService;
import com.tdb.vazhipadu.temple.TempleRequest;
import com.tdb.vazhipadu.temple.TempleService;

/**
 * Deliberately NOT {@code @Transactional}: each order must commit in its own transaction, as in production,
 * otherwise the row locks are never contended and the test proves nothing.
 */
@SpringBootTest
class DailyLimitConcurrencyTest {

    private static final int REQUESTS = 20;
    private static final int LIMIT = 5;
    private static final LocalDate DATE = LocalDate.now(OrderService.IST).plusDays(1);

    @Autowired
    OrderService orderService;
    @Autowired
    OrderLineRepository orderLines;
    @Autowired
    TempleService temples;
    @Autowired
    OfferingService offerings;

    private long templeId;
    private long offeringId;

    @BeforeEach
    void offeringWithLimitOfFive() {
        templeId = temples.create(new TempleRequest("Concurrency temple")).id();
        offeringId = offerings.create(templeId,
                new OfferingRequest("Udayasthamana Pooja", new BigDecimal("5000"), true, LIMIT)).id();
    }

    private PlaceOrderRequest orderForOne() {
        return new PlaceOrderRequest(templeId, DATE, "Devotee", "9876543210", Nakshatra.ASHWINI,
                List.of(new OrderItemRequest(offeringId, 1)));
    }

    @RepeatedTest(3)
    void twentySimultaneousOrdersForOneAgainstLimitFiveExactlyFiveSucceed() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < REQUESTS; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();                         // release all 20 at the same moment
                try {
                    orderService.place(orderForOne());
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
            f.get(30, TimeUnit.SECONDS);            // rethrows anything other than a limit rejection
        }
        pool.shutdown();

        assertThat(succeeded.get()).isEqualTo(LIMIT);
        assertThat(rejected.get()).isEqualTo(REQUESTS - LIMIT);
        assertThat(orderLines.bookedQuantity(offeringId, DATE)).isEqualTo(LIMIT);
    }
}
