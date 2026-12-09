package com.icanon.backend.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;

@Getter
@Builder
@ToString
@AllArgsConstructor
public class BillingDto {
    private String billing_id;
    private Double amount;
    private String currency;
    private String payment_method;
    private String status;
    private Instant paid_at;
    private Instant created_at;
    private String stripe_invoice_id;
}
