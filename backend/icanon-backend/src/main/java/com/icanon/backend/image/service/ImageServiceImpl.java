package com.icanon.backend.image.service;

import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.components.schemas.SocketNotification;
import com.icanon.backend.config.web_socket.WebSocketConfig;
import com.icanon.backend.image.dto.*;
import com.icanon.backend.image.entity.Image;
import com.icanon.backend.image.entity.Tag;
import com.icanon.backend.image.mapper.ImageMapper;
import com.icanon.backend.image.repository.ImageRepository;
import com.icanon.backend.image.repository.TagRepository;
import com.icanon.backend.processing_batch.dto.ImagePayload;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import com.icanon.backend.processing_batch.repository.ProcessingBatchRepository;
import com.icanon.backend.redis.dto.ProgressDto;
import com.icanon.backend.redis.service.RedisService;
import com.icanon.backend.service.ImageProcessingService;
import com.icanon.backend.service.StorageService;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.service.socket.SocketEvent;
import com.icanon.backend.tokens.service.TokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageServiceImpl implements ImageService {

    private final TagRepository tagRepository;
    private final ImageRepository imageRepository;
    private final ProcessingBatchRepository batchRepository;

    private final TokenService tokenService;
    private final ImageProcessingService processingService;
    private final StorageService storageService;
    private final RedisService redisService;

    private final ApplicationEventPublisher eventPublisher;

    private final ImageMapper imageMapper;
    private final ObjectMapper objectMapper;

    // TODO
    @Override
    public ImageDto getImageById(Authentication auth, String id) {
        log.debug("Customers {} requested image {}", auth.getName(), id);
        return null;
    }

    @Override
    @Transactional
    public void addMetrics(RabbitEvent event) {
        MetricDto metrics = objectMapper.convertValue(event.getPayload(), MetricDto.class);
        log.info("[addMetrics] Adding metrics to image {}", metrics);

        Image image = imageRepository.findById(UUID.fromString(metrics.imageId()))
                .orElseThrow(() -> new NotFoundException("Image not found"));

        if (image.isProcessed()) {
            return;
        }

        image.updateMetrics(
                metrics.score(),
                metrics.sharpness(),
                metrics.brightness(),
                metrics.contrast_mid(),
                metrics.contrast_iqr(),
                metrics.noise(),
                metrics.composition(),
                metrics.face_count()
        );

        metrics.tags().forEach((name, confidence) -> {
            Tag tag = tagRepository.findByName(name)
                    .orElseGet(() -> tagRepository.save(
                            Tag.builder()
                                    .name(name)
                                    .build()
                    ));

            image.addTag(tag, confidence);
        });

        imageRepository.save(image);

        log.debug("[addMetrics] incrementing process images for batch {}", metrics.batchId());
        batchRepository.incrementProcessedImages(UUID.fromString(metrics.batchId()));
        ImageSocketDto socketDto = imageMapper.toSocketDto(image);

        cacheImage(image, socketDto);
    }

    @Override
    @Transactional
    public void failedAddMetrics(RabbitEvent event) {
        log.info("[failedAddMetrics] Adding metrics to image");
        MetricDto metrics = objectMapper.convertValue(event.getPayload(), MetricDto.class);

        Image image = imageRepository.findById(UUID.fromString(metrics.imageId()))
                .orElseThrow(() -> new NotFoundException("Image not found"));

        if (image.isProcessed()) {
            return;
        }

        image.processFailed();
        imageRepository.save(image);

        tokenService.refundImageProcess(image.getCustomer().getId(), image.getId(), false);

        batchRepository.incrementFailedImages(UUID.fromString(metrics.batchId()));

        ImageSocketDto socketDto = imageMapper.toSocketDto(image);
        publishEvent(image.getCustomer().getId(), socketDto, WebSocketConfig.IMAGE_CHANNEL);
        publishEvent(
                image.getCustomer().getId(),
                SocketNotification.of(
                        "ERROR",
                        "/batches/%s".formatted(metrics.batchId()),
                        "%s_PROCESS_FAILED".formatted(metrics.batchId()),
                        "PROCESS_FAILED",
                        "Failed to process an image in batch " + metrics.batchId()
                ),
                WebSocketConfig.NOTIFICATION_CHANNEL
        );
    }

    @Override
    @Transactional
    public void failedProcess(RabbitEvent event) {
        log.info("[failedProcess] Failed processing image");
        FailedImageEventDto failedProcess = objectMapper.convertValue(event.getPayload(), FailedImageEventDto.class);

        Image image = imageRepository.findById(UUID.fromString(failedProcess.imageId()))
                .orElseThrow(() -> new NotFoundException("Image not found"));

        image.processFailed();

        log.debug("[failedProcess] incrementing failed images for batch {}", failedProcess.batchId());
        batchRepository.incrementFailedImages(UUID.fromString(failedProcess.batchId()));

        publishEvent(image.getCustomer().getId(), imageMapper.toSocketDto(image), WebSocketConfig.IMAGE_CHANNEL);
        publishEvent(
                image.getCustomer().getId(),
                SocketNotification.of(
                        "ERROR",
                        "/batches/%s".formatted(failedProcess.batchId()),
                        "%s_PROCESS_FAILED".formatted(failedProcess.batchId()),
                        "PROCESS_FAILED",
                        "Failed to process an image in batch " + failedProcess.batchId()
                ),
                WebSocketConfig.NOTIFICATION_CHANNEL
        );
    }

    @Override
    public void storeAndProcessImage(UUID batchId, List<ImagePayload> images) {
        ProcessingBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found"));

        for (ImagePayload payload : images) {
            log.debug("[storeAndProcessImage] Customer {} uploading image {}",
                    batch.getCustomer().getId(), payload.originalFilename());
            try {
                processingService.processSingleImage(batch.getId(), payload);
            } catch (Exception e) {
                // Keep going: one bad image must not stop the rest of the batch.
                log.error("[storeAndProcessImage] unexpected error for image {} in batch {}",
                        payload.originalFilename(), batchId, e);
            }
        }
    }

    @Override
    @Transactional
    public void imageUpscaled(RabbitEvent event) {
        log.info("[imageUpscaled] Upscaling image {}", event.getPayload());
        ImageUpscaledDto upscaledImage = objectMapper.convertValue(event.getPayload(), ImageUpscaledDto.class);

        Image image = imageRepository.findById(UUID.fromString(upscaledImage.imageId()))
                .orElseThrow(() -> new NotFoundException("Image not found"));

        image.setUpscaled(upscaledImage.upscaled());
        imageRepository.save(image);

        ProgressDto progress = redisService.getBatchUpscaledProgress(upscaledImage.batchId());

        ImageSocketDto socket = imageMapper.toSocketDto(image);
        cacheImage(image, socket);
        if (Objects.equals(progress.getStatus(), ProcessingStatus.COMPLETED.name())) {
            publishEvent(
                    image.getCustomer().getId(),
                    SocketNotification.of(
                            "COMPLETE",
                            "/batches/%s".formatted(upscaledImage.batchId()),
                            "%s_UPSCALE_COMPLETE".formatted(upscaledImage.batchId()),
                            "UPSCALE_COMPLETE",
                            "Upscaled images in batch " + upscaledImage.batchId()
                    ),
                    WebSocketConfig.NOTIFICATION_CHANNEL
            );
        }

    }

    @Override
    @Transactional
    public void failedImageUpscale(RabbitEvent event) {
        log.info("[failedImageUpscale] Failed image upscale {}", event.getPayload());
        FailedImageEventDto failedImage = objectMapper.convertValue(event.getPayload(), FailedImageEventDto.class);

        Image image = imageRepository.findById(UUID.fromString(failedImage.imageId()))
                .orElseThrow(() -> new NotFoundException("Image not found"));

        image.setUpscaled(false);
        imageRepository.save(image);
        tokenService.refundImageProcess(image.getCustomer().getId(), image.getId(), true);

        ProgressDto progress = redisService.getBatchUpscaledProgress(failedImage.batchId());
        if (Objects.equals(progress.getStatus(), ProcessingStatus.COMPLETED.name())) {
            publishEvent(
                    image.getCustomer().getId(),
                    SocketNotification.of(
                            "COMPLETE",
                            "/batches/%s".formatted(failedImage.batchId()),
                            "%s_UPSCALE_COMPLETE".formatted(failedImage.batchId()),
                            "UPSCALE_COMPLETE",
                            "Upscaled images in batch " + failedImage.batchId()
                    ),
                    WebSocketConfig.NOTIFICATION_CHANNEL
            );
        } else if (Objects.equals(progress.getStatus(), ProcessingStatus.FAILED.name())) {
            publishEvent(
                    image.getCustomer().getId(),
                    SocketNotification.of(
                            "ERROR",
                            "/batches/%s".formatted(failedImage.batchId()),
                            "%s_UPSCALE_FAILED".formatted(failedImage.batchId()),
                            "UPSCALE_FAILED",
                            "Failed to upscale images in batch " + failedImage.batchId()
                    ),
                    WebSocketConfig.NOTIFICATION_CHANNEL
            );
        }
    }

    private void cacheImage(Image image, ImageSocketDto socket) {
        publishEvent(image.getCustomer().getId(), socket, WebSocketConfig.IMAGE_CHANNEL);

        redisService.cacheImage(socket.getImage());
    }

    private void publishEvent(UUID customerId, Object socketDto, String channel) {
        if (socketDto instanceof ImageSocketDto is) {
            is.getImage().setUrl(storageService.getPresignedUrl(customerId, is.getImage().getUrl()));
            is.getImage().setUpscaledUrl(storageService.getPresignedUrl(customerId, is.getImage().getUpscaledUrl()));
        }

        eventPublisher.publishEvent(
                new SocketEvent<>(
                        customerId.toString(),
                        channel,
                        socketDto
                )
        );

        log.info("[publishEvent] Image {} published", socketDto);
    }

}
