package com.icanon.backend.image.dto;

import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import lombok.*;

@Getter
@Builder
@ToString
@AllArgsConstructor
public class ImageSocketDto {
    private @Setter ProcessingStatus status;
    private ImageDto image;
}
