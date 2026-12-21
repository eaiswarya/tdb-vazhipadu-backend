package com.tdb.vazhipadu.order;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    /** Row-locks the order so two simultaneous cancels can't both succeed. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    /**
     * Keyset page of a temple's orders, newest first. Filters that are null are left out of the SQL entirely
     * (rather than {@code :x is null or ...}), so the database can pick the matching composite index.
     *
     * @param cursor return only orders with an id below this one (the last id of the previous page); null for page 1
     * @param limit  maximum rows to fetch
     */
    default List<Order> search(Long templeId, LocalDate date, OrderStatus status, String phone, Long cursor,
                               int limit) {
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(root.get("temple").get("id"), templeId));
            if (date != null) {
                where.add(cb.equal(root.get("bookingDate"), date));
            }
            if (status != null) {
                where.add(cb.equal(root.get("status"), status));
            }
            if (phone != null) {
                where.add(cb.equal(root.get("devoteePhone"), phone));
            }
            if (cursor != null) {
                where.add(cb.lessThan(root.get("id"), cursor));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        return findBy(spec, q -> q.sortBy(Sort.by(Sort.Direction.DESC, "id")).limit(limit).all());
    }
}
