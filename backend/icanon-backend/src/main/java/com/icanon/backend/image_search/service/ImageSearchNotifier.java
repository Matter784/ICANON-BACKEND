package com.icanon.backend.image_search.service;

import com.icanon.backend.image_search.controller.ImageSearchSseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageSearchNotifier {

    private final ImageSearchSseController sseController;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notify(Map<String, Object> map) {

        SseEmitter emitter = sseController.getEmitter(String.valueOf(map.get("searchId")));

        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("IMAGE_SEARCH_COMPLETE")
                        .data(map.get("images")));

                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notifyError(long searchId) {

        SseEmitter emitter = sseController.getEmitter(String.valueOf(searchId));

        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("ERROR")
                        .data(Map.of("message", "Search failed")));

            } catch (IOException e) {
                emitter.completeWithError(e);
            }
        }
    }
}
