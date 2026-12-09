package com.icanon.backend.service.rabbit.handler;

import com.icanon.backend.service.rabbit.event.RabbitEvent;

public interface EventHandler {
    String type();

    void handleEvent(RabbitEvent event);

    default void handleEventError(RabbitEvent event) {

    }
}
