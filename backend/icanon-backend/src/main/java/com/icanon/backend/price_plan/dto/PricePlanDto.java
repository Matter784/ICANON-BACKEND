package com.icanon.backend.price_plan.dto;

import com.icanon.backend.price_plan.entity.BillingInterval;

import java.math.BigDecimal;

public record PricePlanDto(
        Long subscription_id,
        Long plan_id,
        String name,
        String description,
        BillingInterval billing_interval,
        BigDecimal price,
        long tokens
) {
}
