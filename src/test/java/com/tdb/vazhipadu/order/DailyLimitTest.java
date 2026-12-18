package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.order.OrderDtos.OrderItemRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderRequest;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleRepository;

@SpringBootTest
@Transactional
class DailyLimitTest {

    private static final LocalDate DAY = LocalDate.of(2099, 1, 15);

    @Autowired
    OrderService orderService;
    @Autowired
    OrderLineRepository orderLines;
    @Autowired
    TempleRepository temples;
    @Autowired
    OfferingRepository offerings;

    long templeId;
    long udayasthamana;

    @BeforeEach
    void seed() {
        templeId = temples.save(new Temple("Sree Padmanabha")).getId();
        udayasthamana = offerings.save(
                new Offering(templeId, "Udayasthamana Pooja", new BigDecimal("5000.00"), true, 5)).getId();
    }

    @Test
    void limit5_with4Booked_orderFor2Rejected_orderFor1Succeeds() {
        orderService.place(templeId, request(udayasthamana, 4, DAY));

        assertThatThrownBy(() -> orderService.place(templeId, request(udayasthamana, 2, DAY)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Only 1")
                .extracting(e -> ((BusinessRuleException) e).code()).isEqualTo("DAILY_LIMIT_EXCEEDED");

        orderService.place(templeId, request(udayasthamana, 1, DAY));
        assertThat(orderLines.bookedQuantity(templeId, udayasthamana, DAY)).isEqualTo(5);
    }

    @Test
    void limitIsPerBookingDate() {
        orderService.place(templeId, request(udayasthamana, 5, DAY));

        orderService.place(templeId, request(udayasthamana, 5, DAY.plusDays(1)));   // next day has its own 5

        assertThat(orderLines.bookedQuantity(templeId, udayasthamana, DAY.plusDays(1))).isEqualTo(5);
    }

    @Test
    void offeringWithoutLimit_isNeverCapped() {
        long archana = offerings.save(new Offering(templeId, "Archana", new BigDecimal("50.00"), true)).getId();

        for (int i = 0; i < 3; i++) {
            orderService.place(templeId, request(archana, 100, DAY));
        }

        assertThat(orderLines.bookedQuantity(templeId, archana, DAY)).isEqualTo(300);
    }

    @Test
    void rejectedOrder_savesNothing_evenForItsOtherLines() {
        long archana = offerings.save(new Offering(templeId, "Archana", new BigDecimal("50.00"), true)).getId();
        OrderRequest mixed = new OrderRequest("Anand", "9876543210", Nakshatra.ROHINI, DAY,
                List.of(new OrderItemRequest(archana, 1), new OrderItemRequest(udayasthamana, 6)));

        assertThatThrownBy(() -> orderService.place(templeId, mixed)).isInstanceOf(BusinessRuleException.class);

        assertThat(orderLines.bookedQuantity(templeId, archana, DAY)).isZero();
    }

    static OrderRequest request(long offeringId, int quantity, LocalDate date) {
        return new OrderRequest("Anand", "9876543210", Nakshatra.ROHINI, date,
                List.of(new OrderItemRequest(offeringId, quantity)));
    }
}
