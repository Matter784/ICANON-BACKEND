package com.icanon.backend.service.socket;

public record SocketEvent<T>(
        String id,
        String queue,
        T event
) {
}
