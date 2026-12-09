package com.icanon.backend.service.rabbit;

import com.icanon.backend.common.custom_exception.UnknownEventTypeException;
import com.icanon.backend.config.rabbit.RabbitConfig;
import com.icanon.backend.config.rabbit.RabbitConsumer;
import com.icanon.backend.config.rabbit.RabbitOptions;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.service.rabbit.handler.EventHandler;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class Listener {

    private final EventHandlerRegistry registry;

    private final RabbitConsumer consumer;

    @RabbitListener(queues = RabbitConfig.BACKEND_QUEUE)
    public void listen(Message message, Channel channel) throws Exception {
        log.info("Received Message: {}", message);

        consumer.consume(
                message,
                channel,
                RabbitEvent.class,
                new RabbitOptions(
                        RabbitConfig.APP_EXCHANGE,
                        RabbitConfig.BACKEND_RETRY_KEY,
                        RabbitConfig.BACKEND_DLQ_KEY,
                        3
                ),
                event -> {
                    EventHandler handler = registry.getHandler(event.getType());

                    if (handler == null) {
                        throw new UnknownEventTypeException("No handler for event type " + event.getType());
                    }

                    handler.handleEvent(event);
                },
                event -> {
                    EventHandler handler = registry.getHandler(event.getType());

                    if (handler == null) {
                        throw new UnknownEventTypeException("No handler for event type " + event.getType());
                    }

                    handler.handleEventError(event);
                }
        );
    }
}
