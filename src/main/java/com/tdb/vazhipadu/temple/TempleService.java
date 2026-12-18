package com.tdb.vazhipadu.temple;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tdb.vazhipadu.common.NotFoundException;
import com.tdb.vazhipadu.temple.TempleDtos.TempleRequest;
import com.tdb.vazhipadu.temple.TempleDtos.TempleResponse;

@Service
public class TempleService {

    private final TempleRepository temples;

    public TempleService(TempleRepository temples) {
        this.temples = temples;
    }

    @Transactional
    public TempleResponse create(TempleRequest req) {
        return TempleResponse.from(temples.save(new Temple(req.name().trim())));
    }

    @Transactional(readOnly = true)
    public TempleResponse get(Long id) {
        return TempleResponse.from(require(id));
    }

    /** Loads a temple or fails with 404; used by other modules that work "for a temple". */
    @Transactional(readOnly = true)
    public Temple require(Long id) {
        return temples.findById(id).orElseThrow(() -> new NotFoundException("Temple " + id + " not found"));
    }
}
