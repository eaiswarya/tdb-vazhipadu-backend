package com.tdb.vazhipadu.order;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {

    /**
     * Quantity of an offering already booked for a date, counting confirmed orders only.
     * Filtering on the order's temple + date + status lets idx_orders_temple_date_status drive the query,
     * so it reads one day's orders instead of every line ever booked for the offering. It runs under the
     * offering's row lock, so its cost is paid by every waiting order.
     */
    @Query("""
           select coalesce(sum(l.quantity), 0) from OrderLine l
           where l.order.templeId = :templeId and l.order.bookingDate = :date
             and l.order.status = com.tdb.vazhipadu.order.OrderStatus.CONFIRMED
             and l.offeringId = :offeringId""")
    long bookedQuantity(@Param("templeId") Long templeId, @Param("offeringId") Long offeringId,
                        @Param("date") LocalDate date);
}
