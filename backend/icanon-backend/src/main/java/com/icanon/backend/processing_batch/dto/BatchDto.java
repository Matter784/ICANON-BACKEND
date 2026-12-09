package com.icanon.backend.processing_batch.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class BatchDto {
    private String batch_id;
    private String status;
    private Instant uploaded_at;
    private Integer imageCount;
}
