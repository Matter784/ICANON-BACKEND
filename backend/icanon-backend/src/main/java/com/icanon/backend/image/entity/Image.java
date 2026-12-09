package com.icanon.backend.image.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Getter
@Entity
@Table(
        name = "image",
        indexes = {
                @Index(name = "idx_customer", columnList = "customer_id"),
                @Index(name = "idx_batch", columnList = "batch_id"),
                @Index(name = "idx_score", columnList = "score")
        }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Image {
    @Id
    @Column(name = "image_id", columnDefinition = "BINARY(16)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "customer_id",
            nullable = false,
            updatable = false,
            columnDefinition = "BINARY(16)"
    )
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "batch_id",
            nullable = false,
            updatable = false,
            columnDefinition = "BINARY(16)"
    )
    private ProcessingBatch batch;

    @OneToMany(
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            mappedBy = "image"
    )
    private Set<ImageTag> tags = new HashSet<>();

    @Column(name = "score", precision = 5, scale = 4)
    private BigDecimal score;

    @Column(name = "sharpness", precision = 5, scale = 4)
    private BigDecimal sharpness;

    @Column(name = "brightness", precision = 5, scale = 4)
    private BigDecimal brightness;

    @Column(name = "contrast_midtones", precision = 5, scale = 4)
    private BigDecimal contrastMidtones;

    @Column(name = "contrast_iqr", precision = 5, scale = 4)
    private BigDecimal contrastIqr;

    @Column(name = "noise", precision = 5, scale = 4)
    private BigDecimal noise;

    @Column(name = "composition", precision = 5, scale = 4)
    private BigDecimal composition;

    @Column(name = "faces")
    private int faces;

    @Column(nullable = false)
    private @Setter boolean uploaded = false;

    @Column(nullable = false)
    private boolean processed;

    @Column(nullable = false)
    private @Setter boolean upscaled;

    @Column(nullable = false, updatable = false)
    private String rawFilePath;

    @Column(nullable = false, updatable = false)
    private String viewFilePath;

    private String upscaledFilePath;

    private String upscaledViewFilePath;

    @Column(nullable = false)
    private String mimeType;

    @Column(name = "original_file_name", nullable = false)
    private String originalFileName;

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UuidCreator.getTimeOrdered();
        }
    }

    private static final Map<String, String> EXTENSION = Map.ofEntries(
            Map.entry("image/jpeg", ".jpeg"),
            Map.entry("image/png", ".png"),
            Map.entry("image/webp", ".webp"),
            Map.entry("image/tiff", ".tiff"),
            Map.entry("image/heif", ".heif"),
            Map.entry("image/heic", ".heic"),
            Map.entry("jpeg", ".jpeg"),
            Map.entry("png", ".png"),
            Map.entry("webp", ".webp"),
            Map.entry("tiff", ".tiff"),
            Map.entry("heif", ".heif"),
            Map.entry("heic", ".heic")
    );

    public static Image create(ProcessingBatch batch, String originalFileName, String contentType) {
        Image image = new Image();
        image.id = UuidCreator.getTimeOrdered();

        image.batch = batch;
        image.customer = batch.getCustomer();

        image.originalFileName = originalFileName;

        image.mimeType = contentType.toLowerCase();

        String extension = EXTENSION.get(image.mimeType);
        if (extension == null) {
            throw new IllegalArgumentException("Unsupported content type: " + contentType);
        }


        image.rawFilePath = "users/" + image.customer.getId() + "/images/" +
                image.id + "_raw" + extension;

        image.viewFilePath = "users/" + image.customer.getId() + "/images/" +
                image.id + "_view.webp";

        image.upscaledFilePath = "users/" + image.customer.getId() + "/images/" +
                image.id + "_upscale" + extension;

        image.upscaledViewFilePath = "users/" + image.customer.getId() + "/images/" +
                image.id + "_upscale_view.webp";

        image.processed = false;

        image.upscaled = false;

        return image;
    }

    public void updateMetrics(
            BigDecimal score,
            BigDecimal sharpness,
            BigDecimal brightness,
            BigDecimal contrastMidtones,
            BigDecimal contrastIqr,
            BigDecimal noise,
            BigDecimal composition,
            int faces
    ) {
        this.score = score;
        this.sharpness = sharpness;
        this.brightness = brightness;
        this.contrastMidtones = contrastMidtones;
        this.contrastIqr = contrastIqr;
        this.noise = noise;
        this.composition = composition;
        this.faces = faces;

        this.processed = true;
    }

    public void processFailed() {
        this.processed = false;
    }

    public void addTag(Tag tag, double confidence) {
        ImageTag imageTag = new ImageTag();
        imageTag.setImage(this);
        imageTag.setTag(tag);
        imageTag.setConfidence(confidence);

        imageTag.setId(
                new ImageTagId(
                        this.getId(),
                        tag.getId()
                )
        );

        tags.add(imageTag);
    }

    public void removeTag(Tag tag) {
        tags.removeIf(it -> it.getTag().equals(tag));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Image image = (Image) o;
        return id.equals(image.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return String.format("""
                        {
                            id: %s
                            batch_id: %s
                            file_path: %s
                            score: %s
                            sharpness: %s
                            brightness: %s
                            contrast_midtones: %s
                            contrast_iqr: %s
                            noise: %s
                            composition: %s
                            faces: %d
                        }
                        """,
                id, batch != null ? batch.getId() : null, rawFilePath, score, sharpness, brightness,
                contrastMidtones, contrastIqr, noise, composition, faces
        );
    }

}