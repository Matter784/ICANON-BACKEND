package com.icanon.backend.price_plan.dto;

import jakarta.validation.constraints.*;

public record PricePlanRequest(

        @NotBlank(message = "name is required")
        @Size(min = 3, max = 25)
        String name,

        @NotBlank(message = "description is required")
        @Size(min = 3, max = 250)
        String description,

        @NotNull
        @Positive
        Long priceInCents,

        @NotBlank(message = "currency is required")
        @Size(min = 2, max = 5)
        String currency,

        @NotBlank(message = "billing interval is required")
        @Pattern(regexp = "month|year", message = "billingInterval must be 'month' or 'year'")
        String billingInterval,

        @NotNull
        @Positive
        Long tokens
) {
}
