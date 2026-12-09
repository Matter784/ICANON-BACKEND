package com.icanon.backend.tokens.dto;

import com.icanon.backend.price_plan.entity.BillingInterval;

import java.util.UUID;

public record TokenGrantEvent(
        UUID customerId,
        Long planId,
        Long amount,
        BillingInterval interval
) {
}
