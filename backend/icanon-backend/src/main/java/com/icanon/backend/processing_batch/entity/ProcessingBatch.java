package com.icanon.backend.processing_batch.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.image.entity.Image;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "processing_batch",
        indexes = {
                @Index(name = "idx_customer", columnList = "customer_id")
        }
)
public class ProcessingBatch {

    @Id
    @Column(name = "batch_id", columnDefinition = "BINARY(16)")
    @Setter(AccessLevel.NONE)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProcessingStatus status;

    @Column(name = "total_images", nullable = false)
    private int totalImages;

    @Column(name = "processed_images", nullable = false)
    private int processedImages;

    @Column(name = "failed_images", nullable = false)
    private int failedImages;

    @Setter(AccessLevel.NONE)
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    @OneToMany(
            mappedBy = "batch",
            cascade = CascadeType.ALL, fetch = FetchType.LAZY,
            orphanRemoval = true
    )
    private List<Image> images = new ArrayList<>();

    public static ProcessingBatch create(Customer customer, int totalImages) {
        if (totalImages <= 0) {
            throw new IllegalArgumentException("Batch must contain at least one image");
        }

        ProcessingBatch batch = new ProcessingBatch();
        batch.id = UuidCreator.getTimeOrdered();
        batch.customer = customer;
        batch.status = ProcessingStatus.PENDING;
        batch.uploadedAt = Instant.now();

        batch.processedImages = 0;
        batch.failedImages = 0;
        batch.totalImages = totalImages;
        return batch;
    }

    public void setProcessingStatus(ProcessingStatus status) {
        this.status = status;
    }

    public void incrementProcessedImages() {
        this.processedImages++;

        checkCompleted();
    }

    public void incrementFailedImages() {
        this.failedImages++;

        checkCompleted();
    }

    private void checkCompleted() {
        if (failedImages == totalImages) {
            status = ProcessingStatus.FAILED;
        } else if (processedImages + failedImages == totalImages) {
            status = ProcessingStatus.COMPLETED;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProcessingBatch that = (ProcessingBatch) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return String.format(
                """
                        {
                            id: %s
                            customer_id: %s
                            status: %s
                            uploaded_at: %s
                            images size: %d
                        }
                        """,
                id, customer != null ? customer.getId() : null, status.name(), LocalDateTime.now(), images.size()
        );
    }
}
