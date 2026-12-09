package com.icanon.backend.service;

import com.icanon.backend.image.dto.ConvertImageEvent;
import com.icanon.backend.image.service.ImageService;
import com.icanon.backend.processing_batch.dto.BatchCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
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

    @EventListener
    @Async("imageUploadExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBatchCreatedEvent(BatchCreatedEvent event) {
        imageService.storeAndProcessImage(event.batchId(), event.images());
    }

    @EventListener
    @Async("imageConvertExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void convertImageToWebp(ConvertImageEvent event) {
        conversionService.convertToWebP(event);
    }
}
