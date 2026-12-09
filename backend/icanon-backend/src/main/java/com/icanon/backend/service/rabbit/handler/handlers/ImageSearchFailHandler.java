package com.icanon.backend.service.rabbit.handler.handlers;

import com.icanon.backend.image_search.service.ImageSearchService;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.service.rabbit.handler.EventHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ImageSearchFailHandler implements EventHandler {

    private final ImageSearchService searchService;

    @Override
    public String type() {
        return "FILTER_IMAGES_FAIL";
    }

    @Override
    public void handleEvent(RabbitEvent event) {
        searchService.handleFailEvent(event);
    }
}
