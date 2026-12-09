package com.icanon.backend.config.rabbit;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String APP_EXCHANGE = "app.exchange";

    public static final String IMAGE_QUEUE = "image.queue";
    public static final String IMAGE_RETRY_QUEUE = "image.retry.queue";
    public static final String IMAGE_DEAD_LETTER = "image.dlq";

    public static final String IMAGE_ROUTING_KEY = "image.event.#";
    public static final String IMAGE_REQUEUE = "image.event.requeue";
    public static final String IMAGE_RETRY_KEY = "image.retry";
    public static final String IMAGE_DLQ_KEY = "image.dead";

    public static final String AI_QUEUE = "ai.queue";
    public static final String AI_RETRY_QUEUE = "ai.retry.queue";
    public static final String AI_DLQ = "ai.dlq";

    public static final String AI_ROUTING_KEY = "ai.event.#";
    public static final String AI_REQUEUE = "ai.event.requeue";
    public static final String AI_RETRY_KEY = "ai.retry";
    public static final String AI_DLQ_KEY = "ai.dead";

    public static final String BACKEND_QUEUE = "backend.queue";
    public static final String BACKEND_RETRY_QUEUE = "backend.retry.queue";
    public static final String BACKEND_DLQ = "backend.dlq";

    public static final String BACKEND_ROUTING_KEY = "backend.event.#";
    public static final String BACKEND_REQUEUE = "backend.event.requeue";
    public static final String BACKEND_RETRY_KEY = "backend.retry";
    public static final String BACKEND_DLQ_KEY = "backend.dead";


    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(messageConverter());
        return rabbitTemplate;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();

        factory.setConnectionFactory(connectionFactory);

        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);

        return factory;
    }

    @Bean
    TopicExchange exchange() {
        return new TopicExchange(APP_EXCHANGE);
    }

    @Bean
    Queue imageQueue() {
        return QueueBuilder
                .durable(IMAGE_QUEUE)
                .withArgument("x-dead-letter-exchange", APP_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", IMAGE_RETRY_KEY)
                .build();
    }

    @Bean
    Queue imageRetryQueue() {
        return QueueBuilder.durable(IMAGE_RETRY_QUEUE)
                .withArgument("x-dead-letter-exchange", APP_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", IMAGE_REQUEUE)
                .withArgument("x-message-ttl", 5000)
                .build();
    }

    @Bean
    Queue imageDlq() {
        return QueueBuilder.durable(IMAGE_DEAD_LETTER).build();
    }

    @Bean
    Binding bindImage() {
        return BindingBuilder.bind(imageQueue())
                .to(exchange())
                .with(IMAGE_ROUTING_KEY);
    }

    @Bean
    Binding bindImageRequeue() {
        return BindingBuilder.bind(imageQueue())
                .to(exchange())
                .with(IMAGE_REQUEUE);
    }

    @Bean
    Binding bindImageRetry() {
        return BindingBuilder.bind(imageRetryQueue())
                .to(exchange())
                .with(IMAGE_RETRY_KEY);
    }

    @Bean
    Binding bindImageDlq() {
        return BindingBuilder.bind(imageDlq())
                .to(exchange())
                .with(IMAGE_DLQ_KEY);
    }

    @Bean
    Queue backendQueue() {
        return QueueBuilder.durable(BACKEND_QUEUE)
                .withArgument("x-dead-letter-exchange", APP_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", BACKEND_RETRY_KEY)
                .build();
    }

    @Bean
    Queue backendRetryQueue() {
        return QueueBuilder.durable(BACKEND_RETRY_QUEUE)
                .withArgument("x-dead-letter-exchange", APP_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", BACKEND_REQUEUE)
                .build();
    }

    @Bean
    Queue backendDLQ() {
        return QueueBuilder.durable(BACKEND_DLQ).build();
    }

    @Bean
    Binding bindBackend() {
        return BindingBuilder.bind(backendQueue())
                .to(exchange())
                .with(BACKEND_ROUTING_KEY);
    }

    @Bean
    Binding bindBackendRequeue() {
        return BindingBuilder.bind(backendQueue())
                .to(exchange())
                .with(BACKEND_REQUEUE);
    }

    @Bean
    Binding bindBackendRetry() {
        return BindingBuilder.bind(backendRetryQueue())
                .to(exchange())
                .with(BACKEND_RETRY_KEY);
    }

    @Bean
    Binding bindBackendDeadLetter() {
        return BindingBuilder.bind(backendDLQ())
                .to(exchange())
                .with(BACKEND_DLQ_KEY);
    }

    @Bean
    Queue aiQueue() {
        return QueueBuilder.durable(AI_QUEUE)
                .withArgument("x-dead-letter-exchange", APP_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", AI_RETRY_KEY)
                .build();
    }

    @Bean
    Queue aiRetryQueue() {
        return QueueBuilder.durable(AI_RETRY_QUEUE)
                .withArgument("x-message-ttl", 5000)
                .withArgument("x-dead-letter-exchange", APP_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", AI_REQUEUE)
                .build();
    }

    @Bean
    Queue aiDLQ() {
        return QueueBuilder.durable(AI_DLQ).build();
    }

    @Bean
    Binding bindAi() {
        return BindingBuilder.bind(aiQueue())
                .to(exchange())
                .with(AI_ROUTING_KEY);
    }

    @Bean
    Binding bindAiRequeue() {
        return BindingBuilder.bind(aiQueue())
                .to(exchange())
                .with(AI_REQUEUE);
    }

    @Bean
    Binding bindAiRetry() {
        return BindingBuilder.bind(aiRetryQueue())
                .to(exchange())
                .with(AI_RETRY_KEY);
    }

    @Bean
    Binding bindAiDLQ() {
        return BindingBuilder.bind(aiDLQ())
                .to(exchange())
                .with(AI_DLQ_KEY);
    }


}
