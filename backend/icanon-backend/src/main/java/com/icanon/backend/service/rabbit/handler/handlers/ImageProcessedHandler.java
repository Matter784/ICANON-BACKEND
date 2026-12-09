package com.icanon.backend.service.rabbit.handler.handlers;

import com.icanon.backend.image.service.ImageService;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.service.rabbit.handler.EventHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ImageProcessedHandler implements EventHandler {
    private final ImageService imageService;

    @Override
    public String type() {
        return "IMAGE_PROCESSED";
    }

    @Override
    public void handleEvent(RabbitEvent event) {
        imageService.addMetrics(event);
    }

    @Override
    public void handleEventError(RabbitEvent event) {
        imageService.failedAddMetrics(event);
    }
}
