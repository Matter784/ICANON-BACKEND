package com.icanon.backend.image_search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ImageSort(
        SortField field,
        SortOrder order
) {
    public enum SortField {
        createdAt, peopleCount, score, sharpness, brightness, noise, composition
    }

    public enum SortOrder {ASC, DESC}

    /**
     * Safe defaults when the agent omits sort info.
     */
    public static ImageSort defaultSort() {
        return new ImageSort(SortField.score, SortOrder.DESC);
    }
}
