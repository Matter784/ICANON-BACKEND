package com.icanon.backend.customer_subscription.repository;

import com.icanon.backend.customer_subscription.entity.CustomerSubscription;
import com.icanon.backend.customer_subscription.entity.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerSubscriptionRepository extends JpaRepository<CustomerSubscription, UUID> {
    Optional<CustomerSubscription> findByCustomerIdAndSubscriptionStatus(
            UUID customerId,
            SubscriptionStatus status
    );

    Optional<CustomerSubscription> findTopByCustomerIdOrderByStartDateDesc(UUID customerId);

    Optional<CustomerSubscription> findByCustomerIdAndPricePlanId(
            UUID customerId, Long pricePlanId
    );

    Optional<CustomerSubscription> findByStripeSubscriptionId(String stripeSubscriptionId);

    Optional<CustomerSubscription> findByCustomerIdAndSubscriptionStatusIn(
            UUID customer_id, Collection<SubscriptionStatus> subscriptionStatus
    );

    @Transactional
    @Modifying
    @Query("""
                UPDATE CustomerSubscription cs
                SET cs.subscriptionStatus = :status
                WHERE cs.subscriptionStatus IN :statuses
                AND cs.customer.id = :customerId
            """)
    int updateSubscriptionByCustomerId(
            @Param("customerId") UUID customerId,
            @Param("status") SubscriptionStatus status,
            @Param("statuses") List<SubscriptionStatus> statuses
    );

    @Query("""
                    SELECT cs
                    FROM  CustomerSubscription cs
                    WHERE cs.customer.id = :customerId
                    AND cs.subscriptionStatus IN :statuses
            """)
    List<CustomerSubscription> findByCustomerIdAndStatusIn(
            @Param("customerId") UUID customerId,
            @Param("statuses") List<SubscriptionStatus> statuses
    );

    @Modifying
    void deleteAllByPricePlanId(Long pricePlanId);
}
