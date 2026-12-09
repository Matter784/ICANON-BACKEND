package com.icanon.backend.subscription_plan.dto;

import com.icanon.backend.price_plan.dto.PricePlanDto;

import java.util.List;

public record SubscriptionPlanDto(
        Long subscription_id,
        String name,
        String description,
        List<PricePlanDto> price_plans
) {
}
