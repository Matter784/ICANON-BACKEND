package com.icanon.backend.subscription_plan.controller;

import com.icanon.backend.subscription_plan.dto.SubscriptionPlanDto;
import com.icanon.backend.subscription_plan.dto.SubscriptionPlanRequest;
import com.icanon.backend.subscription_plan.service.SubscriptionPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "Subscription Plans")
@RequestMapping("/api/subscriptions")
public class SubscriptionPlanController {

    private final SubscriptionPlanService subscriptionPlanService;

    //TODO
    @GetMapping("/plans")
    @Operation(summary = "get subscription plans")
    ResponseEntity<List<SubscriptionPlanDto>> getSubscriptionPlans() {
        return ResponseEntity.ok(subscriptionPlanService.getPlans());
    }

    @PostMapping("/plans")
    @Operation(summary = "creating new subscription plan")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Subscription plan created"
            ),
            @ApiResponse(
                    responseCode = "403",
                    ref = "#/components/schemas/ErrorResponse"
            )
    })
    ResponseEntity<?> createSubscriptionPlans(Authentication auth, @RequestBody @Valid SubscriptionPlanRequest request) {
        log.info("Received request to create subscription plan from {}", auth.getName());

        subscriptionPlanService.createSubscriptionPlan(auth, request);

        log.info("{} created a Subscription plan", auth.getName());

        return ResponseEntity.ok().build();
    }
}
