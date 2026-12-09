package com.icanon.backend.redis.service;

import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import com.icanon.backend.redis.dto.ProgressDto;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public interface RedisService {
    ProgressDto getBatchProgress(String batchId);

    void initBatchProgress(ProcessingBatch batch);

    ProgressDto getBatchUpscaledProgress(String batchId);

    void initUpscaledBatchProgress(UUID batchId, int total);

    void cacheImage(ImageDto imageDto);

    ImageDto[] getImages(UUID batchId, int start, int end);
}
