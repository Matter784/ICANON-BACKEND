package com.icanon.backend.image.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConvertImageEvent {
    private String rawFilePath;
    private String viewFilePath;
}
