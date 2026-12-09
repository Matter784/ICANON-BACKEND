package com.icanon.backend.image.dto;

public record ImageValidationResult(
        String format,
        int width,
        int height
) {
}
