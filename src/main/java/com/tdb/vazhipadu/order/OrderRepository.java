package com.tdb.vazhipadu.order;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<TempleOrder, Long>, JpaSpecificationExecutor<TempleOrder> {

    /** Atomic CONFIRMED → CANCELLED. Returns 0 if the order was not confirmed (e.g. cancelled concurrently). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
           update TempleOrder o set o.status = com.tdb.vazhipadu.order.OrderStatus.CANCELLED, o.cancelledAt = :now
           where o.id = :id and o.status = com.tdb.vazhipadu.order.OrderStatus.CONFIRMED""")
    int cancelIfConfirmed(@Param("id") Long id, @Param("now") Instant now);

    /**
     * Keyset page of a temple's orders, newest first. Filters that are null are left out of the SQL entirely,
     * so the database can pick the matching composite index (see V2 migration).
     * Returns up to {@code limit} rows; the caller asks for one extra to know whether another page exists.
     */
    default List<TempleOrder> search(Long templeId, LocalDate date, OrderStatus status, String phone,
                                     Long cursor, int limit) {
        Specification<TempleOrder> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("templeId"), templeId));
            if (date != null) {
                p.add(cb.equal(root.get("bookingDate"), date));
            }
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (phone != null) {
                p.add(cb.equal(root.get("devoteePhone"), phone));
            }
            if (cursor != null) {
                p.add(cb.lessThan(root.get("id"), cursor));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
        return findBy(spec, q -> q.sortBy(Sort.by(Sort.Direction.DESC, "id")).limit(limit).all());
    }
}
