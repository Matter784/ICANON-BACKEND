package com.icanon.backend.common.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record PageRequest(
        @NotNull int page,
        int size
) {
    // JsonCreator lets Jackson call this constructor
    @JsonCreator
    public PageRequest(
            @JsonProperty("page") int page,
            @JsonProperty("size") Integer size
    ) {
        this(page, size != null ? size : 50);
    }
}
