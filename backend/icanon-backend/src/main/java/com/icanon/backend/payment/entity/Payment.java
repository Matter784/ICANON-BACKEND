package com.icanon.backend.payment.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.icanon.backend.billing.entity.Billing;
import com.icanon.backend.billing.entity.CardBrand;
import com.icanon.backend.billing.entity.PaymentMethod;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "payment",
        indexes = {
                @Index(name = "idx_billing", columnList = "billing_id"),
                @Index(name = "idx_stripe_payment_intent", columnList = "stripe_payment_intent_id")
        }
)
public class Payment {
    @Id
    @Column(name = "payment_id", columnDefinition = "BINARY(16)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "billing_id", nullable = false)
    private Billing billing;

    @Column(name = "stripe_payment_intent_id", unique = true)
    private String stripePaymentIntentId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_brand")
    private CardBrand cardBrand;

    @Column(name = "card_last_four")
    private String cardLast4;

    @Column(name = "paid_at")
    private Instant paidAt;

    @PrePersist
    public void prePersist() {
        this.id = UuidCreator.getTimeOrdered();
    }
}
