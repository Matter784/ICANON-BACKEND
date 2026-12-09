package com.icanon.backend.price_plan.repository;

import com.icanon.backend.price_plan.dto.PricePlanDto;
import com.icanon.backend.price_plan.entity.PricePlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PricePlanRepository extends JpaRepository<PricePlan, Long> {
    Optional<PricePlan> findByStripePriceId(String stripeId);

    @Query("""
                SELECT new com.icanon.backend.price_plan.dto.PricePlanDto(
                    pp.subscriptionPlan.id,
                    pp.id,
                    pp.name,
                    pp.description,
                    pp.billingInterval,
                    pp.price,
                    pp.tokens
                )
                FROM PricePlan pp
                WHERE pp.subscriptionPlan.id IN :subscriptionPlanIds
            """)
    List<PricePlanDto> findBySubscriptionPlanIds(List<Long> subscriptionPlanIds);
}
