package com.tdb.vazhipadu.report;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.tdb.vazhipadu.order.TempleOrder;

/** Read-only aggregate queries for the daily collection report. Time window is [from, to) in UTC instants. */
public interface CollectionReportRepository extends Repository<TempleOrder, Long> {

    @Query("""
           select new com.tdb.vazhipadu.report.OfferingCollection(
                      l.offeringId, f.name, sum(l.quantity), sum(l.lineTotal))
           from OrderLine l join l.order o join Offering f on f.id = l.offeringId
           where o.templeId = :templeId and o.placedAt >= :from and o.placedAt < :to
             and o.status = com.tdb.vazhipadu.order.OrderStatus.CONFIRMED
           group by l.offeringId, f.name
           order by l.offeringId""")
    List<OfferingCollection> collectionByOffering(@Param("templeId") Long templeId,
                                                  @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
           select count(o) from TempleOrder o
           where o.templeId = :templeId and o.placedAt >= :from and o.placedAt < :to
             and o.status = com.tdb.vazhipadu.order.OrderStatus.CONFIRMED""")
    long confirmedOrderCount(@Param("templeId") Long templeId, @Param("from") Instant from, @Param("to") Instant to);
}
