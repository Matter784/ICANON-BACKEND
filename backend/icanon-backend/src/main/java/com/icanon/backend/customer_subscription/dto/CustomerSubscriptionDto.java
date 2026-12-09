package com.icanon.backend.customer_subscription.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CustomerSubscriptionDto {
    private String customer_subscription_id;
    private Long plan_id;
    private String status;
    private Instant next_billing_date;
    private Instant start_date;
    private String plan_name;
}
