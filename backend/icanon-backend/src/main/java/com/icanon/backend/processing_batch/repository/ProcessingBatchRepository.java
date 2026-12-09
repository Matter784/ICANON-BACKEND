package com.icanon.backend.processing_batch.repository;

import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProcessingBatchRepository extends JpaRepository<ProcessingBatch, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM ProcessingBatch b WHERE b.id= :id")
    ProcessingBatch findByIdForUpdate(@Param("id") UUID id);

    @Modifying
    @Query("""
            UPDATE ProcessingBatch b
            SET
                b.failedImages = b.failedImages + 1,
                b.status = CASE
                    WHEN (b.failedImages = b.totalImages)
                        THEN com.icanon.backend.processing_batch.entity.ProcessingStatus.FAILED
            
                    WHEN (b.processedImages + b.failedImages) = b.totalImages
                        THEN com.icanon.backend.processing_batch.entity.ProcessingStatus.COMPLETED
            
                    ELSE b.status
                END
            WHERE b.id = :id
            """)
    void incrementFailedImages(UUID id);

    @Modifying
    @Query("""
            UPDATE ProcessingBatch b
            SET
                b.processedImages = b.processedImages + 1,
                b.status = CASE
                    WHEN (b.failedImages = b.totalImages)
                        THEN com.icanon.backend.processing_batch.entity.ProcessingStatus.FAILED
            
                    WHEN (b.processedImages + b.failedImages) = b.totalImages
                        THEN com.icanon.backend.processing_batch.entity.ProcessingStatus.COMPLETED
            
                    ELSE b.status
                END
            
            WHERE b.id = :id
            """)
    void incrementProcessedImages(UUID id);

    @Query(value = """
                SELECT processed_images, failed_images, total_images, status
                FROM processing_batch
                WHERE batch_id = :id
            """, nativeQuery = true)
    List<Object[]> getBatchStateNative(@Param("id") UUID id);

    Page<ProcessingBatch> findByCustomer_Id(UUID customerId, Pageable pageable);
}
