package com.icanon.backend.image_search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiFilterResponse(
        String userId,
        long tokenUsage,
        long searchResultId,
        ImageFilters filters,
        ImageSort sort,
        AiPagination pagination
) {
}
