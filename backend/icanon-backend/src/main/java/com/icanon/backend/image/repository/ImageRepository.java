package com.icanon.backend.image.repository;

import com.icanon.backend.image.dto.ImageRecord;
import com.icanon.backend.image.entity.Image;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ImageRepository extends JpaRepository<Image, UUID>, JpaSpecificationExecutor<Image> {
    Page<Image> findByBatchId(UUID id, Pageable pageable);

    @Query("""
            SELECT i FROM Image i
            WHERE i.batch.id = :id
            AND i.score >= :score
            """)
    Page<Image> findByBatchIdAndScore(UUID id, Double score, Pageable pageable);

    @Query("""
            SELECT i FROM Image i
            WHERE i.batch.id = :id
            AND i.score >= :score
            ORDER BY i.score DESC
            """)
    List<Image> findByBatchIdAndScore(UUID id, Double score);

    @Query("""
                SELECT new com.icanon.backend.image.dto.ImageRecord(
                    i.id,
                    i.viewFilePath,
                    i.score,
                    i.sharpness,
                    i.brightness,
                    i.composition,
                    i.contrastIqr,
                    i.contrastMidtones,
                    i.noise
                )
                FROM Image i
                WHERE i.id IN :imageIds
            """)
    Page<ImageRecord> findAllRecords(List<UUID> imageIds, Pageable pageable);

    @Modifying
    @Query("""
                UPDATE Image i
                SET i.upscaled = :upscaled
                WHERE  i.id = :id
            """)
    void setUpscaled(UUID id, boolean upscaled);
}
