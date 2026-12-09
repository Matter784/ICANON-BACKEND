package com.icanon.backend.customer_subscription.controller;

import com.icanon.backend.components.schemas.ErrorResponse;
import com.icanon.backend.customer_subscription.dto.CheckoutRequest;
import com.icanon.backend.customer_subscription.dto.CheckoutResponse;
import com.icanon.backend.customer_subscription.dto.CustomerSubscriptionDto;
import com.icanon.backend.customer_subscription.service.CustomerSubscriptionService;
import com.icanon.backend.utility.annotations.CommonApiResponses;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "Subscriptions")
@RequestMapping("/api/subscriptions")
public class CustomerSubscriptionController {

    @Value("${stripe.webhook.secret}")
    private String stripeWebhookSecret;

    private final CustomerSubscriptionService customerSubscriptionService;

    @GetMapping("/me")
    @Operation(summary = "get customer subscription")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Subscription returned",
                    content = @Content(schema = @Schema(implementation = CustomerSubscriptionDto.class))
            )
    })
    ResponseEntity<CustomerSubscriptionDto> myPlan(Authentication auth) {
        log.info("{} pinged for subscription", auth.getName());
        return ResponseEntity.ok(customerSubscriptionService.myPlan(auth));
    }

    @PostMapping("/checkout")
    @Operation(summary = "stripe checkout")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Return stripe checkout url",
                    content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
            )
    })
    ResponseEntity<CheckoutResponse> checkout(Authentication auth, @Valid @RequestBody CheckoutRequest request) throws StripeException {
        log.info("{} checkout for plan {}", auth.getName(), request.planId());

        CheckoutResponse response = customerSubscriptionService.checkout(auth, request);

        log.info("{} checkout created", auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/pause")
    @Operation(summary = "pause subscription")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "subscription paused"
            )
    })
    ResponseEntity<?> pause(Authentication auth) {
        log.info("{} pause subscription request", auth.getName());

        customerSubscriptionService.pauseSubscription(auth);

        log.info("{} subscription paused", auth.getName());
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/resume")
    @Operation(summary = "resume subscription")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "subscription resumed"
            )
    })
    ResponseEntity<?> resume(Authentication auth) {
        log.info("{} resume subscription request", auth.getName());

        customerSubscriptionService.resumeSubscription(auth);

        log.info("{} subscription resumed", auth.getName());
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/cancel")
    @Operation(summary = "cancel subscription")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "subscription cancelled"
            )
    })
    ResponseEntity<?> cancel(Authentication auth) {
        log.info("{} cancel subscription request", auth.getName());

        customerSubscriptionService.cancelSubscription(auth);

        log.info("{} subscription cancelled", auth.getName());
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/webhook")
    @Operation(summary = "stripe webhook")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "webhook processed"
            )
    })
    public ResponseEntity<?> stripeWebhook(
            @RequestHeader("Stripe-Signature") String sigHeader,
            @RequestBody String payload,
            HttpServletRequest request
    ) {

        log.info("Stripe webhook received");

        Event event;

        try {
            event = Webhook.constructEvent(
                    payload,
                    sigHeader,
                    stripeWebhookSecret
            );
        } catch (SignatureVerificationException e) {
            log.error("Stripe webhook signature verification failed");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(
                            ErrorResponse.of(400, "BAD_REQUEST", e.getMessage(), request.getRequestURI())
                    );
        }

        customerSubscriptionService.processWebhook(event);

        log.info("Stripe webhook processed");
        return ResponseEntity.status(HttpStatus.OK).build();
    }
}
