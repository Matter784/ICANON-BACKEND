package com.icanon.backend.service.rabbit.event;

import lombok.*;

import java.util.Map;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
public class RabbitEvent {
    private String type;
    private Map<String, Object> payload;
}
