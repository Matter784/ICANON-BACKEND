package com.icanon.backend.config.rabbit;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

public class RabbitMessageUtils {
    private RabbitMessageUtils() {
    }

    public static Message incrementRetry(Message original) {

        int retryCount = getRetryCount(original) + 1;

        MessageProperties newProps = new MessageProperties();
        newProps.getHeaders().putAll(original.getMessageProperties().getHeaders());
        newProps.setHeader("x-retry-count", retryCount);

        return new Message(original.getBody(), newProps);
    }

    public static int getRetryCount(Message message) {
        Object value = message.getMessageProperties().getHeader("x-retry-count");

        return switch (value) {
            case Integer i -> i;
            case Long l -> l.intValue();
            case null, default -> 0;
        };

    }
}