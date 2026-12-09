package com.icanon.backend.image.dto;

import lombok.*;

@Getter
@Builder
@ToString
@AllArgsConstructor
public class ImageDto {
    private String image_id;
    private String batchId;
    private String originalFilename;
    private @Setter String url;
    private @Setter String upscaledUrl;
    private double score;
    private double sharpness_score;
    private double brightness_score;
    private double composition_score;
    private double contrast_iqr_score;
    private double contrast_mid_score;
    private double noise_score;
    private boolean upscaled;
}
