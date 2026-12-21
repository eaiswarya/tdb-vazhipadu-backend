package com.tdb.vazhipadu.offering;

import java.util.Collection;
import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OfferingRepository extends JpaRepository<Offering, Long> {

    List<Offering> findByTempleIdOrderByName(Long templeId);

    /**
     * Loads and row-locks ({@code SELECT ... FOR UPDATE}) the offerings until the transaction ends, so concurrent
     * orders for the same offering check its daily limit one at a time. Ascending id order means two orders
     * touching the same offerings always lock them in the same order and cannot deadlock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Offering o where o.id in :ids order by o.id")
    List<Offering> findAllForUpdate(@Param("ids") Collection<Long> ids);
}
