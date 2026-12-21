package com.tdb.vazhipadu.order;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {

    /** Total quantity of an offering already booked for a booking date. */
    @Query("""
           select coalesce(sum(l.quantity), 0) from OrderLine l
           where l.offering.id = :offeringId and l.order.bookingDate = :date""")
    long bookedQuantity(@Param("offeringId") Long offeringId, @Param("date") LocalDate date);
}
