package com.icanon.backend.service;

import com.icanon.backend.common.custom_exception.InsufficientTokensException;
import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.components.schemas.SocketNotification;
import com.icanon.backend.config.rabbit.RabbitConfig;
import com.icanon.backend.config.rabbit.RabbitProducer;
import com.icanon.backend.config.rabbit.RabbitPublishEvent;
import com.icanon.backend.config.web_socket.WebSocketConfig;
import com.icanon.backend.image.dto.ConvertImageEvent;
import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.image.dto.ImageSocketDto;
import com.icanon.backend.image.dto.ImageValidationResult;
import com.icanon.backend.image.entity.Image;
import com.icanon.backend.image.mapper.ImageMapper;
import com.icanon.backend.image.repository.ImageRepository;
import com.icanon.backend.processing_batch.dto.ImagePayload;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import com.icanon.backend.processing_batch.repository.ProcessingBatchRepository;
import com.icanon.backend.redis.service.RedisService;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.service.socket.SocketEvent;
import com.icanon.backend.tokens.service.TokenService;
import com.icanon.backend.utility.validators.ImageValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageProcessingService {

    private final ProcessingBatchRepository batchRepository;
    private final ImageRepository imageRepository;

    private final ImageValidator imageValidator;

    private final ImageMapper imageMapper;

    private final StorageService storageService;
    private final StorageUploadService uploadService;
    private final TokenService tokenService;
    private final RedisService redisService;

    private final RabbitProducer eventProducer;

    private final ApplicationEventPublisher publisher;

    public void processSingleImage(UUID batchId, ImagePayload payload) {
        ProcessingBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("batch not found"));

        ProcessingStatus status = batch.getStatus();

        InputStream validationStream =
                new ByteArrayInputStream(payload.bytes());

        ImageValidationResult vr;
        try {
            vr = imageValidator.validate(validationStream);
        } catch (Exception e) {
            // Unsupported format (e.g. HEIC), corrupt file or too many pixels.
            // Count it as failed and tell the user instead of letting the exception
            // abort the rest of the batch and leave it stuck in PROCESSING.
            log.warn("[processSingleImage] rejected image {} in batch {}: {}",
                    payload.originalFilename(), batchId, e.getMessage());
            rejectInvalidImage(batch, payload, e);
            return;
        }

        Image image = createImage(batch, payload, vr);

        try {
            uploadService.uploadImageWithRetry(image.getRawFilePath(), payload);

            continueProcessing(image, batch, payload, vr);

            try {
                if (payload.upscale()) {
                    tokenService.debitImageProcess(
                            image.getCustomer().getId(),
                            image.getId(),
                            vr.width(),
                            vr.height(),
                            true
                    );
                    upscaleImage(image, batch);
                }
            } catch (Exception e) {
                log.error("Error while processing image", e);
            }

            convertImage(image.getRawFilePath(), image.getViewFilePath());

            image.setUploaded(true);
            imageRepository.save(image);
        } catch (Exception e) {
            log.error("[storeAndProcessImage] process image failed", e);
            batch.incrementFailedImages();
            status = batch.getStatus();

            image.processFailed();
            batchRepository.save(batch);
            imageRepository.save(image);

            ImageSocketDto socketDto = (image.isUploaded())
                    ? imageMapper.toSocketDto(image, status)
                    : ImageSocketDto.builder()
                      .status(status)
                      .image(
                              ImageDto.builder()
                              .batchId(image.getBatch().getId().toString())
                              .build()
                      )
                      .build();


            UUID customerId = image.getCustomer().getId();
            publishEvent(
                    customerId,
                    socketDto,
                    WebSocketConfig.IMAGE_CHANNEL
            );

            if (e instanceof InsufficientTokensException) {
                publishEvent(
                        customerId,
                        SocketNotification.of(
                                "ERROR",
                                "/batches/" + batchId,
                                "%s_INSUFFICIENT_TOKENS".formatted(batchId),
                                "INSUFFICIENT_TOKENS",
                                e.getMessage()
                        ),
                        WebSocketConfig.NOTIFICATION_CHANNEL
                );
            } else if (e instanceof NotFoundException) {
                publishEvent(
                        customerId,
                        SocketNotification.of(
                                "ERROR",
                                "/batches/" + batchId,
                                "%s_NOT_FOUND".formatted(batchId),
                                "NOT_FOUND",
                                e.getMessage()
                        ),
                        WebSocketConfig.NOTIFICATION_CHANNEL
                );
            } else {
                publishEvent(
                        customerId,
                        SocketNotification.of(
                                "ERROR",
                                "/batches/" + batchId,
                                "%s_INTERNAL_SERVER_ERROR".formatted(batchId),
                                "INTERNAL_SERVER_ERROR",
                                "Unexpected error while storing image"
                        ),
                        WebSocketConfig.NOTIFICATION_CHANNEL
                );
            }
            log.error("[storeAndProcessImage] process image failed", e);
        }
    }

    private void rejectInvalidImage(ProcessingBatch batch, ImagePayload payload, Exception cause) {
        batch.incrementFailedImages();
        batchRepository.save(batch);

        UUID customerId = batch.getCustomer().getId();
        UUID batchId = batch.getId();

        publishEvent(
                customerId,
                ImageSocketDto.builder()
                        .status(batch.getStatus())
                        .image(
                                ImageDto.builder()
                                        .batchId(batchId.toString())
                                        .build()
                        )
                        .build(),
                WebSocketConfig.IMAGE_CHANNEL
        );

        String reason = (cause.getMessage() != null) ? cause.getMessage() : "Invalid image";
        publishEvent(
                customerId,
                SocketNotification.of(
                        "ERROR",
                        "/batches/" + batchId,
                        "%s_INVALID_IMAGE".formatted(batchId),
                        "INVALID_IMAGE",
                        "%s could not be processed: %s".formatted(payload.originalFilename(), reason)
                ),
                WebSocketConfig.NOTIFICATION_CHANNEL
        );
    }

    private Image createImage(ProcessingBatch batch, ImagePayload payload, ImageValidationResult vr) {
        Image image = Image.create(
                batch,
                payload.originalFilename(),
                vr.format()
        );

        return imageRepository.save(image);
    }

    private void continueProcessing(Image image, ProcessingBatch batch, ImagePayload payload, ImageValidationResult vr) {

        tokenService.debitImageProcess(image.getCustomer().getId(), image.getId(), vr.width(), vr.height(), false);

        RabbitEvent rabbitEvent = RabbitEvent.builder()
                .type("IMAGE_PROCESS")
                .build();

        Map<String, Object> p = Map.of(
                "imageId", image.getId().toString(),
                "batchId", image.getBatch().getId().toString(),
                "customerId", image.getCustomer().getId().toString(),
                "filePath", image.getRawFilePath()
        );

        if (batch.getStatus() != ProcessingStatus.PROCESSING) {
            batch.setProcessingStatus(ProcessingStatus.PROCESSING);
            batchRepository.save(batch);
        }

        rabbitEvent.setPayload(p);
        eventProducer.publish(new RabbitPublishEvent(
                RabbitConfig.APP_EXCHANGE,
                "image.event.process",
                rabbitEvent
        ));
    }

    private void upscaleImage(Image image, ProcessingBatch batch) {
        redisService.initUpscaledBatchProgress(batch.getId(), batch.getTotalImages());

        RabbitEvent event = RabbitEvent.builder()
                .type("IMAGE_UPSCALE")
                .build();

        Map<String, Object> p = Map.of(
                "imageId", image.getId().toString(),
                "batchId", batch.getId().toString(),
                "customerId", image.getCustomer().getId().toString(),
                "rawPath", image.getRawFilePath(),
                "upscalePath", image.getUpscaledFilePath(),
                "upscaleViewPath", image.getUpscaledViewFilePath(),
                "contentType", image.getMimeType()
        );

        event.setPayload(p);
        eventProducer.publish(new RabbitPublishEvent(
                RabbitConfig.APP_EXCHANGE,
                "image.event.upscale",
                event
        ));
    }

    private void convertImage(String rawFilePath, String viewFilePath) {
        ConvertImageEvent event = ConvertImageEvent.builder()
                .rawFilePath(rawFilePath)
                .viewFilePath(viewFilePath)
                .build();

        publisher.publishEvent(event);
    }

    private void publishEvent(UUID customerId, Object socketDto, String channel) {
        if (socketDto instanceof ImageSocketDto s) {
            if (s.getImage().getUrl() != null) {
                s.getImage().setUrl(storageService.getPresignedUrl(customerId, s.getImage().getUrl()));
            }
        }

        publisher.publishEvent(
                new SocketEvent<>(
                        customerId.toString(),
                        channel,
                        socketDto
                )
        );
        log.info("[publishEvent] Image {} published", socketDto);
    }
}
