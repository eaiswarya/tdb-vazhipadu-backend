package com.tdb.vazhipadu.temple;

import java.net.URI;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/temples")
public class TempleController {

    private final TempleService service;

    public TempleController(TempleService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TempleResponse> create(@Valid @RequestBody TempleRequest request) {
        TempleResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/temples/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public TempleResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
