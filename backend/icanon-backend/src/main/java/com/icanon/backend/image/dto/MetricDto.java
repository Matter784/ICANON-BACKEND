package com.icanon.backend.image.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.Map;


@Builder
public record MetricDto(
        String imageId,
        String batchId,
        BigDecimal score,
        BigDecimal sharpness,
        BigDecimal brightness,
        BigDecimal contrast_mid,
        BigDecimal contrast_iqr,
        BigDecimal noise,
        BigDecimal composition,
        Integer face_count,
        Map<String, Double> tags
) {
}
