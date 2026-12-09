package com.icanon.backend.service;

import com.icanon.backend.processing_batch.dto.ImagePayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.support.RetrySynchronizationManager;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkClientException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageUploadService {

    private final StorageService storageService;

    @Retryable(
            retryFor = {
                    IOException.class,
                    SdkClientException.class
            },
            maxAttempts = 3,
            backoff = @Backoff(
                    delay = 2000,
                    multiplier = 2,
                    maxDelay = 10000
            )
    )
    public void uploadImageWithRetry(String filePath, ImagePayload payload)
            throws IOException, SdkClientException {

        int retryCount = Objects.requireNonNull(RetrySynchronizationManager
                        .getContext())
                .getRetryCount();

        log.info("Upload retry {} for image {}", retryCount, filePath);

        try (InputStream is =
                     new ByteArrayInputStream(payload.bytes())) {

            storageService.uploadFile(
                    is,
                    payload.bytes().length,
                    payload.contentType(),
                    filePath
            );
        }
    }
}
