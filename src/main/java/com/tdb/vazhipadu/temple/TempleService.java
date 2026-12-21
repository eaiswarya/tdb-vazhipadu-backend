package com.tdb.vazhipadu.temple;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.NotFoundException;

@Service
public class TempleService {

    private final TempleRepository temples;

    public TempleService(TempleRepository temples) {
        this.temples = temples;
    }

    @Transactional
    public TempleResponse create(TempleRequest request) {
        return TempleResponse.from(temples.save(new Temple(request.name().strip())));
    }

    @Transactional(readOnly = true)
    public TempleResponse get(Long id) {
        return TempleResponse.from(require(id));
    }

    /** Loads a temple or fails with 404; shared by the offering and order services. */
    @Transactional(readOnly = true)
    public Temple require(Long id) {
        return temples.findById(id).orElseThrow(() -> new NotFoundException("Temple " + id + " not found"));
    }
}
