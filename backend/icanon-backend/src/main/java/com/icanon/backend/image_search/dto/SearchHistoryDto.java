package com.icanon.backend.image_search.dto;

import com.icanon.backend.processing_batch.entity.ProcessingStatus;

import java.time.Instant;

public record SearchHistoryDto(
        Long searchId,
        String message,
        ProcessingStatus status,
        Instant createdAt,
        int imageCount
) {
}
