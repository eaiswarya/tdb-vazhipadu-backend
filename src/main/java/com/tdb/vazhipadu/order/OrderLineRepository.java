package com.tdb.vazhipadu.order;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {

    /** Quantity of an offering already booked for a date, counting confirmed orders only. */
    @Query("""
           select coalesce(sum(l.quantity), 0) from OrderLine l
           where l.offeringId = :offeringId and l.order.bookingDate = :date
             and l.order.status = com.tdb.vazhipadu.order.OrderStatus.CONFIRMED""")
    long bookedQuantity(@Param("offeringId") Long offeringId, @Param("date") LocalDate date);
}
