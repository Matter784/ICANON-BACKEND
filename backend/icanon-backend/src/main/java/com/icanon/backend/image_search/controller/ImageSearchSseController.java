package com.icanon.backend.image_search.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/image-search")
@Tag(name = "Image Search", description = "Image filtering SSE endpoints")
public class ImageSearchSseController {

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    @GetMapping("/stream/{searchId}")
    public SseEmitter stream(Authentication auth, @PathVariable String searchId) {
        SseEmitter emitter = new SseEmitter(0L);

        emitters.put(searchId, emitter);

        emitter.onCompletion(() -> emitters.remove(searchId));
        emitter.onTimeout(() -> emitters.remove(searchId));

        return emitter;
    }

    public SseEmitter getEmitter(String requestId) {
        return emitters.get(requestId);
    }
}
