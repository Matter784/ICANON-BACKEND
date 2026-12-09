package com.icanon.backend.customer_subscription.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.icanon.backend.billing.entity.Billing;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.price_plan.entity.PricePlan;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "customer_subscription",
        indexes = {
                @Index(name = "idx_customer", columnList = "customer_id"),
                @Index(name = "idx_price_plan", columnList = "price_plan_id"),
                @Index(name = "idx_stripe_subscription", columnList = "stripe_subscription_id")
        }
)
public class CustomerSubscription {

    @Id
    @Setter(AccessLevel.NONE)
    @Column(name = "customer_subscription_id", columnDefinition = "BINARY(16)")
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "price_plan_id", nullable = false)
    private PricePlan pricePlan;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_status", nullable = false)
    private SubscriptionStatus subscriptionStatus;

    @Column(name = "start_date", nullable = false)
    private Instant startDate;

    @Column(name = "next_billing_date")
    private Instant nextBillingDate;

    @Column(name = "stripe_subscription_id", unique = true)
    private String stripeSubscriptionId;

    @Builder.Default
    @OneToMany(mappedBy = "customerSubscription", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
    private List<Billing> billings = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UuidCreator.getTimeOrdered();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CustomerSubscription that = (CustomerSubscription) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "{\nid: " + id + "\ncustomer: " + customer.getId() + " " + customer.getName() +
                "\nprice plan: " + pricePlan.getId() + pricePlan.getSubscriptionPlan().getName() +
                "\nsubscriptionStatus: " + subscriptionStatus + "\nstart date: " + startDate +
                "\nnext billing date: " + nextBillingDate;
    }
}
