package com.icanon.backend.service;

import com.icanon.backend.image.dto.ConvertImageEvent;
import com.icanon.backend.image.service.ImageService;
import com.icanon.backend.processing_batch.dto.BatchCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImageEventListener {

    private final ImageService imageService;
    private final ImageConversionService conversionService;

    // Published inside BatchServiceImpl.upload's transaction, so wait for the commit
    // (the batch row must exist before the images are processed).
    @Async("imageUploadExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleBatchCreatedEvent(BatchCreatedEvent event) {
        imageService.storeAndProcessImage(event.batchId(), event.images());
    }

    // Published from ImageProcessingService, which runs on the async upload thread with
    // no transaction. Without fallbackExecution Spring silently drops the event and the
    // "_view.webp" file is never created, so every image shows up broken in the app.
    @Async("imageConvertExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void convertImageToWebp(ConvertImageEvent event) {
        conversionService.convertToWebP(event);
    }
}
