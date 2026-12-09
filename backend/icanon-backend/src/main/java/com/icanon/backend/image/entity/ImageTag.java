package com.icanon.backend.image.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "image_tag",
        indexes = {
                @Index(name = "idx_tag_id", columnList = "tag_id"),
                @Index(name = "idx_image_id", columnList = "image_id")
        }
)
public class ImageTag {

    @EmbeddedId
    @Builder.Default
    private ImageTagId id = new ImageTagId();

    @ManyToOne
    @MapsId("imageId")
    @JoinColumn(name = "image_id")
    private Image image;

    @ManyToOne
    @MapsId("tagId")
    @JoinColumn(name = "tag_id")
    private Tag tag;

    private Double confidence;
}
