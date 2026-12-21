package com.tdb.vazhipadu.report;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.tdb.vazhipadu.order.OrderLine;

public interface CollectionRepository extends Repository<OrderLine, Long> {

    /**
     * Quantity and amount per offering for a temple's non-cancelled orders placed in {@code [from, to)}.
     * Amounts come from the line totals stored at order time, so later price edits never change a past report.
     */
    @Query("""
           select new com.tdb.vazhipadu.report.OfferingCollection(
                      l.offering.id, l.offering.name, sum(l.quantity), sum(l.lineTotal))
           from OrderLine l
           where l.order.temple.id = :templeId
             and l.order.placedAt >= :from and l.order.placedAt < :to
             and l.order.status <> com.tdb.vazhipadu.order.OrderStatus.CANCELLED
           group by l.offering.id, l.offering.name
           order by l.offering.name""")
    List<OfferingCollection> collectionByOffering(@Param("templeId") Long templeId, @Param("from") Instant from,
                                                  @Param("to") Instant to);
}
