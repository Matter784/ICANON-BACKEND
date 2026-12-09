package com.icanon.backend.price_plan.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BillingInterval {
    YEARLY(1),
    MONTHLY(12);

    private final int months;

    public static BillingInterval fromValue(int value) {
        for (BillingInterval billingInterval : BillingInterval.values()) {
            if (billingInterval.months == value) {
                return billingInterval;
            }
        }
        throw new IllegalArgumentException("invalid billing interval");
    }
}
