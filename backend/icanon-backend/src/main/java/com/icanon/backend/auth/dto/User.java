package com.icanon.backend.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Builder
public class User {
    private String name;
    private String surname;
    private String email;
    private String cellphone;
}
