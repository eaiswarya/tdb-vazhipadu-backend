package com.tdb.vazhipadu.temple;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class TempleDtos {

    private TempleDtos() {
    }

    public record TempleRequest(@NotBlank @Size(max = 200) String name) {
    }

    public record TempleResponse(Long id, String name) {

        static TempleResponse from(Temple t) {
            return new TempleResponse(t.getId(), t.getName());
        }
    }
}
