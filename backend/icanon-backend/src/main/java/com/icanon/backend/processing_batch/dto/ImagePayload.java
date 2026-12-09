package com.icanon.backend.processing_batch.dto;

public record ImagePayload(
        String originalFilename,
        String contentType,
        byte[] bytes,
        Boolean upscale
) {
}
