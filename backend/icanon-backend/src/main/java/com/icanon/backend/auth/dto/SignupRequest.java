package com.icanon.backend.auth.dto;

import com.icanon.backend.utility.annotations.ValidPhoneNumber;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 50, message = "Name must be at least 2 characters")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])[A-Za-z]+([`'-]?[A-Za-z]+)*$",
                message = "Name must be a valid name"
        )
        String name,

        @NotBlank(message = "Surname is required")
        @Size(min = 2, max = 50, message = "Surname must be at least 2 characters")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])[A-Za-z]+([`'-]?[A-Za-z]+)*$",
                message = "Surname must be a valid name"
        )
        String surname,

        @Email(message = "Invalid email")
        @NotBlank(message = "Email is required")
        String email,

        @ValidPhoneNumber
        String cellphone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @Pattern(
                regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d).+$",
                message = "Password must contain uppercase, lowercase, number, and special character"
        )
        String password
) {
}
