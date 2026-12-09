package com.icanon.backend.subscription_plan.service;

import com.icanon.backend.subscription_plan.dto.SubscriptionPlanDto;
import com.icanon.backend.subscription_plan.dto.SubscriptionPlanRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface SubscriptionPlanService {

    void createSubscriptionPlan(Authentication auth, SubscriptionPlanRequest request);

    List<SubscriptionPlanDto> getPlans();

    void deleteSubscriptionPlan(Authentication auth, Long id);
}
