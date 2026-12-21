package com.tdb.vazhipadu.order;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.tdb.vazhipadu.ApiTestSupport;

/** Orders are placed for 20 Jan 2026; the clock then moves to decide whether cancelling is still allowed. */
class CancellationWindowApiTest extends ApiTestSupport {

    private static final String BOOKING_DATE = "2026-01-20";
    private static final String PHONE = "9876543210";

    @MockitoBean
    Clock clock;

    private long orderId;

    @BeforeEach
    void orderForTwentiethJanuary() throws Exception {
        when(clock.instant()).thenReturn(Instant.parse("2026-01-16T04:30:00Z"));
        long templeId = createTemple("Kaviyoor");
        long archana = createOffering(templeId, "Archana", "50", true);
        orderId = placeOrder(templeId, archana, 1, BOOKING_DATE, PHONE);
    }

    @Test
    void orderCanBeCancelledOnItsBookingDate() throws Exception {
        when(clock.instant()).thenReturn(Instant.parse("2026-01-20T18:29:00Z"));   // 23:59 IST on 20 Jan

        mvc.perform(post("/api/orders/" + orderId + "/cancel")).andExpect(status().isOk());
    }

    @Test
    void orderCannotBeCancelledAfterItsBookingDate() throws Exception {
        when(clock.instant()).thenReturn(Instant.parse("2026-01-20T18:30:00Z"));   // 00:00 IST on 21 Jan

        mvc.perform(post("/api/orders/" + orderId + "/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_PERFORMED"));
    }
}
