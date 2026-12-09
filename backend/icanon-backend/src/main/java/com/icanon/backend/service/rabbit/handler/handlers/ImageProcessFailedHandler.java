package com.icanon.backend.service.rabbit.handler.handlers;

import com.icanon.backend.image.service.ImageService;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.service.rabbit.handler.EventHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ImageProcessFailedHandler implements EventHandler {

    private final ImageService imageService;

    @Override
    public String type() {
        return "IMAGE_PROCESS_FAILED";
    }

    @Override
    public void handleEvent(RabbitEvent event) {
        imageService.failedProcess(event);
    }
}
