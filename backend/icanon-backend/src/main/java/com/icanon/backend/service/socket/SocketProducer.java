package com.icanon.backend.service.socket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SocketProducer {

    private final SimpMessagingTemplate messageTemplate;

    public void send(SocketEvent socketEvent) {
        messageTemplate.convertAndSendToUser(
                socketEvent.id(),
                socketEvent.queue(),
                socketEvent.event()
        );
    }
}
