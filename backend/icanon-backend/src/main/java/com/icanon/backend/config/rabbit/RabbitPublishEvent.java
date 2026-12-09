package com.icanon.backend.config.rabbit;

import com.icanon.backend.service.rabbit.event.RabbitEvent;

public record RabbitPublishEvent(
        String exchange,
        String routingKey,
        RabbitEvent event
) {

}
