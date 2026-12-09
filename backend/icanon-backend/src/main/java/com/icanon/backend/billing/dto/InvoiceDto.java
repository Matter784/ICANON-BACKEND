package com.icanon.backend.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class InvoiceDto {
    private String billing_id;
    private String customer_subscription_id;
    private Double amount;
    private String currency;
    private String status;
    private Instant paid_at;
    private String stripe_invoice_id;
}
