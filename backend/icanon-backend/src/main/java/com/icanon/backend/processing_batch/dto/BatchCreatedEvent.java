package com.icanon.backend.processing_batch.dto;

import java.util.List;
import java.util.UUID;

public record BatchCreatedEvent(
        UUID batchId,
        List<ImagePayload> images
) {
}
