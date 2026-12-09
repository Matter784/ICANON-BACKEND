package com.icanon.backend.image_search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiPagination(
        int page,
        int size
) {
    public static AiPagination defaults() {
        return new AiPagination(0, 20);
    }
}