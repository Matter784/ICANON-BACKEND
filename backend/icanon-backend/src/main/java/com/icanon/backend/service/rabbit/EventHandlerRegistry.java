package com.icanon.backend.service.rabbit;

import com.icanon.backend.service.rabbit.handler.EventHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class EventHandlerRegistry {
    private final Map<String, EventHandler> handlers = new HashMap<>();

    public EventHandlerRegistry(List<EventHandler> eventHandlers) {
        for (EventHandler h : eventHandlers) {
            handlers.put(h.type(), h);
        }
    }

    public EventHandler getHandler(String type) {
        return handlers.get(type);
    }
}
