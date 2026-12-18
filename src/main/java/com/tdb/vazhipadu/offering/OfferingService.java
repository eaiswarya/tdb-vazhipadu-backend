package com.tdb.vazhipadu.offering;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.BusinessRuleException;
import com.tdb.vazhipadu.common.NotFoundException;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingRequest;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingResponse;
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
    public OfferingResponse create(Long templeId, OfferingRequest req) {
        temples.require(templeId);
        String name = req.name().trim();
        if (offerings.existsByTempleIdAndName(templeId, name)) {
            throw duplicateName(name);
        }
        return OfferingResponse.from(offerings.save(
                new Offering(templeId, name, req.price(), req.activeOrDefault(), req.dailyLimit())));
    }

    @Transactional
    public OfferingResponse update(Long templeId, Long id, OfferingRequest req) {
        Offering offering = offerings.findByIdAndTempleId(id, templeId)
                .orElseThrow(() -> new NotFoundException("Offering " + id + " not found in temple " + templeId));
        String name = req.name().trim();
        if (offerings.existsByTempleIdAndNameAndIdNot(templeId, name, id)) {
            throw duplicateName(name);
        }
        offering.update(name, req.price(), req.activeOrDefault(), req.dailyLimit());
        return OfferingResponse.from(offering);
    }

    @Transactional(readOnly = true)
    public List<OfferingResponse> list(Long templeId) {
        temples.require(templeId);
        return offerings.findByTempleIdOrderByIdAsc(templeId).stream().map(OfferingResponse::from).toList();
    }

    private static BusinessRuleException duplicateName(String name) {
        return new BusinessRuleException("OFFERING_NAME_TAKEN", "An offering named '" + name + "' already exists");
    }
}
