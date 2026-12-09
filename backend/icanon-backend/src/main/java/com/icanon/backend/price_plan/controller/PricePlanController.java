package com.icanon.backend.price_plan.controller;

import com.icanon.backend.price_plan.service.PricePlanService;
import com.icanon.backend.utility.annotations.CommonApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "Price Plans")
@RequestMapping("/api/subscriptions/plans")
public class PricePlanController {

    private final PricePlanService pricePlanService;

    @DeleteMapping("{id}")
    @CommonApiResponses
    @Operation(summary = "delete price plan")
    ResponseEntity<?> deletePricePlan(Authentication auth, @PathVariable Long id) {
        pricePlanService.deletePricePlan(auth, id);
        log.info("{} deleted price plan {}", auth.getName(), id);
        return ResponseEntity.ok().build();
    }
}
