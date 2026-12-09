package com.icanon.backend.config.rabbit;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitConsumer {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public <T> void consume(
            Message message,
            Channel channel,
            Class<T> type,
            RabbitOptions options,
            Consumer<T> handler,
            Consumer<T> dlqHandler
    ) throws Exception {

        long tag = message.getMessageProperties().getDeliveryTag();

        T event = objectMapper.readValue(message.getBody(), type);

        try {
            handler.accept(event);
            channel.basicAck(tag, false);
        } catch (Exception e) {

            int retries = RabbitMessageUtils.getRetryCount(message);

            if (retries >= options.maxRetries()) {
                rabbitTemplate.convertAndSend(
                        options.exchange(),
                        options.dlqKey(),
                        message
                );

                log.error("Event {} sent to dlq", event, e);
                dlqHandler.accept(event);
            } else {
                rabbitTemplate.send(
                        options.exchange(),
                        options.retryKey(),
                        RabbitMessageUtils.incrementRetry(message)
                );

                log.warn("Event {} sent to retry queue", event, e);
            }

            channel.basicAck(tag, false);
        }

    }

}
