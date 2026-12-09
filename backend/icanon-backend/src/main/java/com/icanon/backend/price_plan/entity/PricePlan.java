package com.icanon.backend.price_plan.entity;

import com.icanon.backend.common.converter.BillingIntervalConverter;
import com.icanon.backend.customer_subscription.entity.CustomerSubscription;
import com.icanon.backend.subscription_plan.entity.SubscriptionPlan;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
        name = "price_plan",
        indexes = {
                @Index(name = "idx_subscription_plan", columnList = "subscription_plan_id"),
                @Index(name = "idx_stripe_price", columnList = "stripe_price_id")
        }
)
public class PricePlan {

    @Id
    @Setter(AccessLevel.NONE)
    @Column(name = "price_plan_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @ManyToOne
    @JoinColumn(name = "subscription_plan_id", nullable = false)
    private SubscriptionPlan subscriptionPlan;

    @Convert(converter = BillingIntervalConverter.class)
    @Column(name = "billing_interval", nullable = false)
    private BillingInterval billingInterval;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private long tokens;
    
    @Column(name = "stripe_price_id", nullable = false, unique = true)
    private String stripePriceId;

    @Builder.Default
    @OneToMany(mappedBy = "pricePlan", cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REFRESH})
    private List<CustomerSubscription> customerSubscriptions = new ArrayList<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PricePlan pricePlan = (PricePlan) o;
        return id != null && id.equals(pricePlan.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "{\nid: " + id + "\nsubscription plan: " + subscriptionPlan + "\nbilling interval: " +
                billingInterval + "\nprice: " + price + "\n}";
    }
}
