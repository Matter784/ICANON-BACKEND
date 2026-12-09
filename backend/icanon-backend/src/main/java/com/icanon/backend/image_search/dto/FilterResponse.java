package com.icanon.backend.image_search.dto;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
public class FilterResponse {
    private long searchId;
    private String status;
}
