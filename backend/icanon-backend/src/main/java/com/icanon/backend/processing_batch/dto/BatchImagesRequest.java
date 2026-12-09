package com.icanon.backend.processing_batch.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record BatchImagesRequest(
        String sortBy,
        String orderBy
) {
    @JsonCreator
    public BatchImagesRequest(
            @JsonProperty("sortBy") String sortBy,
            @JsonProperty("orderBy") String orderBy
    ) {
        this.sortBy = sortBy != null ? sortBy : "desc";
        this.orderBy = orderBy != null ? orderBy : "uploadedAt";
    }
}
