package com.icanon.backend.image.dto;

public record FailedImageEventDto(
        String imageId,
        String batchId
) {
}
