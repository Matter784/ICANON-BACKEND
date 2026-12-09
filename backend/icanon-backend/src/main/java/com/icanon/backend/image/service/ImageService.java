package com.icanon.backend.image.service;

import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.processing_batch.dto.ImagePayload;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public interface ImageService {

    ImageDto getImageById(Authentication auth, String id);

    void addMetrics(RabbitEvent event);

    void failedAddMetrics(RabbitEvent event);

    void failedProcess(RabbitEvent event);

    void storeAndProcessImage(UUID batchId, List<ImagePayload> images);

    void imageUpscaled(RabbitEvent event);

    void failedImageUpscale(RabbitEvent event);
}
