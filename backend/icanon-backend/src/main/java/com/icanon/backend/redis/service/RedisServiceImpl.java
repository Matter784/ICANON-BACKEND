package com.icanon.backend.redis.service;

import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import com.icanon.backend.redis.dto.ProgressDto;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@AllArgsConstructor
public class RedisServiceImpl implements RedisService {

    private StringRedisTemplate redisTemplate;
    private RedisTemplate<String, Object> objectRedisTemplate;

    @Override
    public ProgressDto getBatchProgress(String batchId) {
        String key = "batch:" + batchId;

        Map<Object, Object> data = redisTemplate.opsForHash().entries(key);

        int total = Integer.parseInt((String) data.get("total"));
        int processed = Integer.parseInt((String) data.get("processed"));
        int failed = Integer.parseInt((String) data.get("failed"));

        int progress = (processed + failed) * 100 / total;


        return ProgressDto.builder()
                .total(total)
                .completed(processed)
                .percentage(progress + failed)
                .build();
    }

    @Override
    public void initBatchProgress(ProcessingBatch batch) {
        String key = "batch:" + batch.getId();

        redisTemplate.opsForHash().putAll(key, Map.of(
                "total", String.valueOf(batch.getTotalImages()),
                "processed", "0",
                "failed", "0",
                "status", "PENDING"
        ));

        redisTemplate.expire(key, 60, TimeUnit.MINUTES);
    }

    @Override
    public void initUpscaledBatchProgress(UUID batchId, int total) {
        String key = "batch:upscale:" + batchId;

        redisTemplate.opsForHash().putAll(key, Map.of(
                "total", String.valueOf(total),
                "upscaled", "0",
                "failed", "0",
                "status", "PENDING"
        ));

        redisTemplate.expire(key, 60, TimeUnit.MINUTES);
    }

    @Override
    public ProgressDto getBatchUpscaledProgress(String batchId) {
        String key = "batch:upscale:" + batchId;

        Map<Object, Object> data = redisTemplate.opsForHash().entries(key);
        int total = Integer.parseInt((String) data.get("total"));
        int upscaled = Integer.parseInt((String) data.get("upscaled"));
        int failed = Integer.parseInt((String) data.get("failed"));
        String status = data.get("status").toString();

        int completed = upscaled + failed;
        int progress = (upscaled + failed) * 100 / total;

        return ProgressDto.builder()
                .total(total)
                .completed(completed)
                .percentage(progress + failed)
                .status(status)
                .build();
    }

    @Override
    public void cacheImage(ImageDto imageDto) {
        String batchImagesKey = "batch:" + imageDto.getBatchId() + ":images";
        String imageKey = "image:" + imageDto.getImage_id();

        redisTemplate.opsForZSet()
                .addIfAbsent(batchImagesKey, imageDto.getImage_id(), imageDto.getScore());
        redisTemplate.expire(batchImagesKey, 55, TimeUnit.MINUTES);

        objectRedisTemplate.opsForValue()
                .set(imageKey, imageDto, 55, TimeUnit.MINUTES);

        log.info("image cache success.");
    }

    @Override
    public ImageDto[] getImages(UUID batchId, int start, int end) {
        String key = "batch:" + batchId.toString() + ":images";
        Set<String> imageIds = redisTemplate.opsForZSet()
                .reverseRange(key, start, end);

        List<ImageDto> imageDtos = imageIds.stream()
                .map(id -> (ImageDto) objectRedisTemplate.opsForValue().get("image:" + id))
                .toList();

        return imageDtos.toArray(new ImageDto[0]);
    }
}
