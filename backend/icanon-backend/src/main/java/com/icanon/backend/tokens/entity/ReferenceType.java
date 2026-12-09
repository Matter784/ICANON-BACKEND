package com.icanon.backend.tokens.entity;

public enum ReferenceType {
    SUBSCRIPTION,
    IMAGE_PROCESS,
    IMAGE_UPSCALE,
    AI_AGENT;

    public static ReferenceType fromString(String value) {
        for (ReferenceType type : ReferenceType.values()) {
            if (type.toString().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid reference type: " + value);
    }
}
