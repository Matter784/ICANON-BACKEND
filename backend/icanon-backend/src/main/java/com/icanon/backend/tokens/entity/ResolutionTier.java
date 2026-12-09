package com.icanon.backend.tokens.entity;

import lombok.Getter;

@Getter
public enum ResolutionTier {
    SD_480P(50),
    HD_720P(120),
    FULL_HD_1080P(250),
    QHD_1440P(400),
    UHD_4K(600),
    ULTRA(1000);

    private final int tokens;

    ResolutionTier(int tokens) {
        this.tokens = tokens;
    }
}
