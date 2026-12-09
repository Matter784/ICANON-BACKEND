package com.icanon.backend.customer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CustomerDto {
    private String name;
    private String surname;
    private String email;
    private String cellphone;
}
