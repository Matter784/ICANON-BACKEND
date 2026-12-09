package com.icanon.backend.config.web_socket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor
                .getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }

        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes == null) {
            log.warn("WS CONNECT — no session attributes, rejecting");
            return null; // reject the CONNECT
        }

        Object userId = sessionAttributes.get("userId"); // UUID set by HttpHandshakeInterceptor
        if (userId == null) {
            log.warn("WS CONNECT — no userId in session, rejecting");
            return null;
        }

        String userIdStr = userId.toString();
        accessor.setUser(() -> userIdStr);
        log.info("WS CONNECT authenticated user: {}", userIdStr);

        return message; // ← was calling super which drops the mutated accessor
    }
}
