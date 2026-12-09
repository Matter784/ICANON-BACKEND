package com.icanon.backend.customer_subscription.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CheckoutResponse {
    private String url;
}
