package com.tdb.vazhipadu.temple;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tdb.vazhipadu.temple.TempleDtos.TempleRequest;
import com.tdb.vazhipadu.temple.TempleDtos.TempleResponse;

@RestController
@RequestMapping("/api/temples")
public class TempleController {

    private final TempleService service;

    public TempleController(TempleService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TempleResponse create(@Validated @RequestBody TempleRequest req) {
        return service.create(req);
    }

    @GetMapping("/{id}")
    public TempleResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
