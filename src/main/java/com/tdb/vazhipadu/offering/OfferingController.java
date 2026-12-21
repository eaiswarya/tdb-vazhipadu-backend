package com.tdb.vazhipadu.offering;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OfferingController {

    private final OfferingService service;

    public OfferingController(OfferingService service) {
        this.service = service;
    }

    @PostMapping("/temples/{templeId}/offerings")
    public ResponseEntity<OfferingResponse> create(@PathVariable Long templeId,
                                                   @Valid @RequestBody OfferingRequest request) {
        OfferingResponse created = service.create(templeId, request);
        return ResponseEntity.created(URI.create("/api/offerings/" + created.id())).body(created);
    }

    @GetMapping("/temples/{templeId}/offerings")
    public List<OfferingResponse> list(@PathVariable Long templeId) {
        return service.list(templeId);
    }

    @PutMapping("/offerings/{id}")
    public OfferingResponse update(@PathVariable Long id, @Valid @RequestBody OfferingRequest request) {
        return service.update(id, request);
    }
}
