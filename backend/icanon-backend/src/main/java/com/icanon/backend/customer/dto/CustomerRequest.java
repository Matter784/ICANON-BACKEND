package com.icanon.backend.customer.dto;

import com.icanon.backend.utility.annotations.ValidPhoneNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @Size(min = 2, max = 50)
        @NotBlank(message = "Name is required")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])[A-Za-z]+(['-]?[A-Za-z]+)*$",
                message = "Name must contain only letters and optionally an apostrophe or dash"
        )
        String name,

        @Size(min = 2, max = 50)
        @NotBlank(message = "Surname is required")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])[A-Za-z]+(['-]?[A-Za-z]+)*$",
                message = "Surname must contain only letters and optionally an apostrophe or dash"
        )
        String surname,

        @NotBlank
        @ValidPhoneNumber
        String cellphone
) {
}
