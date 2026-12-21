package com.tdb.vazhipadu.temple;

public record TempleResponse(Long id, String name) {

    static TempleResponse from(Temple temple) {
        return new TempleResponse(temple.getId(), temple.getName());
    }
}
