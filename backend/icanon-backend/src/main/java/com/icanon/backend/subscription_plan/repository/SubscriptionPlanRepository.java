package com.icanon.backend.subscription_plan.repository;

import com.icanon.backend.subscription_plan.dto.SubscriptionPlanDto;
import com.icanon.backend.subscription_plan.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

    @Query("""
                SELECT new com.icanon.backend.subscription_plan.dto.SubscriptionPlanDto(
                    sp.id,
                    sp.name,
                    sp.description,
                    null
                )
                FROM SubscriptionPlan sp
            """)
    List<SubscriptionPlanDto> getAll();

    @Modifying
    @Query("""
                DELETE FROM SubscriptionPlan sp
                WHERE sp.id = :id
                AND NOT EXISTS (
                    SELECT pp
                    FROM PricePlan pp
                    WHERE pp.subscriptionPlan.id = sp.id
                )
            """)
    void deleteIfNoPricePlan(Long id);
}
