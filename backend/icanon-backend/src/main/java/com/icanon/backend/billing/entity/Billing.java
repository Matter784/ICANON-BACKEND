package com.icanon.backend.billing.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.customer_subscription.entity.CustomerSubscription;
import com.icanon.backend.payment.entity.Payment;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "billing",
        indexes = {
                @Index(name = "idx_customer_subscription_id", columnList = "customer_subscription_id"),
                @Index(name = "idx_stripe_invoice_id", columnList = "stripe_invoice_id")
        }
)
public class Billing {

    @Id
    @Column(name = "billing_id", columnDefinition = "BINARY(16)")
    @Setter(AccessLevel.NONE)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_subscription_id", nullable = false)
    private CustomerSubscription customerSubscription;

    @OneToMany(fetch = FetchType.LAZY, cascade = {
            CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REFRESH, CascadeType.DETACH
    }, mappedBy = "billing")
    @Builder.Default
    private Set<Payment> payments = new HashSet<>();

    @Column(name = "stripe_invoice_id", unique = true)
    private String stripeInvoiceId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BillingStatus status;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Setter(AccessLevel.NONE)
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UuidCreator.getTimeOrdered();
        }

        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
