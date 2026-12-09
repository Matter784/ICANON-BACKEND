package com.icanon.backend.image_search.entity;

import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "image_search",
        indexes = {
                @Index(name = "idx_customer", columnList = "customer_id")
        }
)
public class ImageSearch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_search_id", nullable = false, updatable = false)
    private long id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false, updatable = false)
    private Customer customer;

    @Column(nullable = false, updatable = false)
    private String message;

    @ElementCollection
    @CollectionTable(
            name = "image_search_result_images",
            joinColumns = @JoinColumn(name = "image_search_id")
    )
    @Builder.Default
    @Column(name = "image_id")
    private List<UUID> images = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    private ProcessingStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }
}
