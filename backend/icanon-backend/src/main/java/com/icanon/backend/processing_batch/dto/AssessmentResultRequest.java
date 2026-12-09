package com.icanon.backend.processing_batch.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AssessmentResultRequest(
        @NotNull BigDecimal score,

        @NotNull Integer face_count,

        @NotNull BigDecimal sharpness,

        @NotNull BigDecimal contrast_mid,
        
        @NotNull BigDecimal contrast_iqr,
        
        @NotNull BigDecimal noise,
        
        @NotNull BigDecimal composition,
        
        @NotNull BigDecimal brightness,

        String error
) {
}
