package com.icanon.backend.redis.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class ProgressDto {
    private int total;
    private int completed;
    private int percentage;
    private String status;
}
