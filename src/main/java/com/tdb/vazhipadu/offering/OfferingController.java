package com.tdb.vazhipadu.offering;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tdb.vazhipadu.offering.OfferingDtos.OfferingRequest;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingResponse;

@RestController
@RequestMapping("/api/temples/{templeId}/offerings")
public class OfferingController {

    private final OfferingService service;

    public OfferingController(OfferingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferingResponse create(@PathVariable Long templeId, @Validated @RequestBody OfferingRequest req) {
        return service.create(templeId, req);
    }

    @GetMapping
    public List<OfferingResponse> list(@PathVariable Long templeId) {
        return service.list(templeId);
    }

    @PutMapping("/{id}")
    public OfferingResponse update(@PathVariable Long templeId, @PathVariable Long id,
                                   @Validated @RequestBody OfferingRequest req) {
        return service.update(templeId, id, req);
    }
}
