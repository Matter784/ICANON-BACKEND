package com.icanon.backend.service.socket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@EnableAsync
@EnableRetry
@RequiredArgsConstructor
public class SocketListener {

    private final SocketProducer socketProducer;

    @Async
    @Retryable(
            retryFor = Exception.class,
            maxAttempts = 5,
            backoff = @Backoff(
                    delay = 2000,
                    multiplier = 2.0,
                    maxDelay = 10000
            )
    )
    @EventListener
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void listen(SocketEvent socketEvent) {
        socketProducer.send(socketEvent);
    }

}
