package com.tdb.vazhipadu.offering;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.NotFoundException;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleService;

@Service
public class OfferingService {

    private final OfferingRepository offerings;
    private final TempleService temples;

    public OfferingService(OfferingRepository offerings, TempleService temples) {
        this.offerings = offerings;
        this.temples = temples;
    }

    @Transactional
    public OfferingResponse create(Long templeId, OfferingRequest request) {
        Temple temple = temples.require(templeId);
        Offering offering = new Offering(temple, request.name().strip(), request.price(), request.active(),
                request.dailyLimit());
        return OfferingResponse.from(offerings.save(offering));
    }

    @Transactional(readOnly = true)
    public List<OfferingResponse> list(Long templeId) {
        temples.require(templeId);
        return offerings.findByTempleIdOrderByName(templeId).stream().map(OfferingResponse::from).toList();
    }

    @Transactional
    public OfferingResponse update(Long id, OfferingRequest request) {
        Offering offering = offerings.findById(id)
                .orElseThrow(() -> new NotFoundException("Offering " + id + " not found"));
        offering.update(request.name().strip(), request.price(), request.active(),
                request.dailyLimit());
        return OfferingResponse.from(offering);
    }
}
