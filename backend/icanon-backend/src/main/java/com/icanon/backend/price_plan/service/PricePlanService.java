package com.icanon.backend.price_plan.service;

import org.springframework.security.core.Authentication;

public interface PricePlanService {
    void deletePricePlan(Authentication auth, Long id);
}
