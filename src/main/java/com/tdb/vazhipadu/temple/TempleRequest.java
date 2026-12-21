package com.tdb.vazhipadu.temple;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TempleRequest(@NotBlank @Size(max = 200) String name) {
}
