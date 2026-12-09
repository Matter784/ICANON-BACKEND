package com.icanon.backend.image.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ImageRecord(
        UUID image_id,
        String url,
        BigDecimal score,
        BigDecimal sharpness_score,
        BigDecimal brightness_score,
        BigDecimal composition_score,
        BigDecimal contrast_iqr_score,
        BigDecimal contrast_mid_score,
        BigDecimal noise_score
) {
    public ImageRecord withUrl(String url) {
        return new ImageRecord(
                this.image_id,
                url,
                this.score,
                this.sharpness_score,
                this.brightness_score,
                this.composition_score,
                this.contrast_iqr_score,
                this.contrast_mid_score,
                this.noise_score
        );
    }
}
