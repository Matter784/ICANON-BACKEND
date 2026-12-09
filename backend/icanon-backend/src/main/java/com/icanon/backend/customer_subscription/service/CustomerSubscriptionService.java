package com.icanon.backend.customer_subscription.service;

import com.icanon.backend.customer_subscription.dto.CheckoutRequest;
import com.icanon.backend.customer_subscription.dto.CheckoutResponse;
import com.icanon.backend.customer_subscription.dto.CustomerSubscriptionDto;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import org.springframework.security.core.Authentication;

public interface CustomerSubscriptionService {
    CustomerSubscriptionDto myPlan(Authentication auth);

    CheckoutResponse checkout(Authentication auth, CheckoutRequest request) throws StripeException;

    void processWebhook(Event event);

    void pauseSubscription(Authentication auth);

    void cancelSubscription(Authentication auth);

    void resumeSubscription(Authentication auth);
}
