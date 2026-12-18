package com.tdb.vazhipadu.offering;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OfferingRepository extends JpaRepository<Offering, Long> {

    List<Offering> findByTempleIdOrderByIdAsc(Long templeId);

    Optional<Offering> findByIdAndTempleId(Long id, Long templeId);

    boolean existsByTempleIdAndName(Long templeId, String name);

    boolean existsByTempleIdAndNameAndIdNot(Long templeId, String name, Long id);

    /**
     * SELECT … FOR UPDATE on the given offerings, in ascending id order. Concurrent orders for the same offering
     * queue here until the holder commits; the fixed order means two orders can never lock each other's rows
     * in opposite order (deadlock).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Offering o where o.id in :ids order by o.id")
    List<Offering> findAllForUpdate(@Param("ids") Collection<Long> ids);
}
