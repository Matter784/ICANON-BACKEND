package com.icanon.backend.image_search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ImageFilters(

        // ── People / faces ──────────────────────────────────────────────────
        Integer minPeople,
        Integer maxPeople,

        // ── Date range ──────────────────────────────────────────────────────
        LocalDate dateFrom,
        LocalDate dateTo,

        // ── Overall quality score  [0, 1] ───────────────────────────────────
        BigDecimal minScore,
        BigDecimal maxScore,
        QualityTier qualityTier,

        // ── Individual metrics  [0, 1] ──────────────────────────────────────
        BigDecimal minSharpness,
        BigDecimal maxSharpness,

        BigDecimal minBrightness,
        BigDecimal maxBrightness,

        BigDecimal minContrastMidtones,
        BigDecimal maxContrastMidtones,

        BigDecimal minContrastIqr,
        BigDecimal maxContrastIqr,

        BigDecimal minNoise,
        BigDecimal maxNoise,

        BigDecimal minComposition,
        BigDecimal maxComposition,

        // ── Semantic tags ───────────────────────────────────────────────────
        List<String> tags

) {
    public enum QualityTier {LOW, MEDIUM, HIGH}
}

