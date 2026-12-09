package com.icanon.backend.subscription_plan.dto;

import com.icanon.backend.price_plan.dto.PricePlanRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SubscriptionPlanRequest(

        @NotBlank(message = "name is required")
        @Size(min = 3, max = 25)
        String name,

        @NotBlank(message = "description is required")
        @Size(min = 3, max = 250)
        String description,

        @NotNull(message = "price plans are required")
        List<PricePlanRequest> pricePlans
) {
}
