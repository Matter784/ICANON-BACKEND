package com.icanon.backend.config.rabbit;

public record RabbitOptions(
        String exchange,
        String retryKey,
        String dlqKey,
        int maxRetries
) {
}
