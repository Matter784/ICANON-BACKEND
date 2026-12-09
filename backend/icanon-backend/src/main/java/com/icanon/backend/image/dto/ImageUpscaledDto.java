package com.icanon.backend.image.dto;

public record ImageUpscaledDto(
        String imageId,
        String batchId,
        Boolean upscaled
) {
}
