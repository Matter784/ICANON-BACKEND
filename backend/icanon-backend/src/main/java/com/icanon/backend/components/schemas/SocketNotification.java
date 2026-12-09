package com.icanon.backend.components.schemas;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

@Getter
@Builder
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SocketNotification {
    private String type;
    private String link;
    private String key;
    private String title;
    private String message;

    public static SocketNotification of(String type, String link, String key, String title, String message) {
        return SocketNotification.builder().type(type).link(link).key(key).title(title).message(message).build();
    }
}
