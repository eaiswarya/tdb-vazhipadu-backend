package com.tdb.vazhipadu.offering;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferingRepository extends JpaRepository<Offering, Long> {

    List<Offering> findByTempleIdOrderByIdAsc(Long templeId);

    Optional<Offering> findByIdAndTempleId(Long id, Long templeId);

    boolean existsByTempleIdAndName(Long templeId, String name);

    boolean existsByTempleIdAndNameAndIdNot(Long templeId, String name, Long id);
}
