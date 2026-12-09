package com.icanon.backend.customer_subscription.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.icanon.backend.billing.entity.Billing;
import com.icanon.backend.billing.entity.BillingStatus;
import com.icanon.backend.billing.entity.CardBrand;
import com.icanon.backend.billing.entity.PaymentMethod;
import com.icanon.backend.billing.repository.BillingRepository;
import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.custom_exception.UserNotFoundException;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.customer.repository.CustomerRepository;
import com.icanon.backend.customer_subscription.dto.CheckoutRequest;
import com.icanon.backend.customer_subscription.dto.CheckoutResponse;
import com.icanon.backend.customer_subscription.dto.CustomerSubscriptionDto;
import com.icanon.backend.customer_subscription.entity.CustomerSubscription;
import com.icanon.backend.customer_subscription.entity.SubscriptionStatus;
import com.icanon.backend.customer_subscription.mapper.CustomerSubscriptionMapper;
import com.icanon.backend.customer_subscription.repository.CustomerSubscriptionRepository;
import com.icanon.backend.payment.entity.Payment;
import com.icanon.backend.payment.entity.PaymentStatus;
import com.icanon.backend.price_plan.entity.BillingInterval;
import com.icanon.backend.price_plan.entity.PricePlan;
import com.icanon.backend.price_plan.repository.PricePlanRepository;
import com.icanon.backend.tokens.dto.TokenGrantEvent;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.*;
import com.stripe.model.checkout.Session;
import com.stripe.param.PaymentIntentRetrieveParams;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.icanon.backend.utility.stripe.StripeOperations.withRetry;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerSubscriptionServiceImpl implements CustomerSubscriptionService {

    @Value("${stripe.secret.key}")
    private String secretKey;

    @Value("${frontend.url}")
    private String frontendUrl;

    private final PricePlanRepository planRepository;
    private final CustomerRepository customerRepository;
    private final BillingRepository billingRepository;
    private final CustomerSubscriptionRepository subscriptionRepo;

    private final CustomerSubscriptionMapper mapper;
    private final ApplicationEventPublisher publisher;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
    }

    @Override
    public CustomerSubscriptionDto myPlan(Authentication auth) {
        UUID userid = UUID.fromString(auth.getName());

        if (!customerRepository.existsById(userid)) throw new NotFoundException("User not found");
        CustomerSubscription customerSub = subscriptionRepo
                .findByCustomerIdAndSubscriptionStatus(userid, SubscriptionStatus.ACTIVE)
                .or(() -> subscriptionRepo.findTopByCustomerIdOrderByStartDateDesc(userid))
                .orElse(null);


        return (customerSub != null)
                ? mapper.toDto(customerSub)
                : CustomerSubscriptionDto.builder()
                  .plan_id(null)
                  .next_billing_date(null)
                  .customer_subscription_id(null)
                  .plan_name("None")
                  .start_date(null)
                  .status(null)
                  .build();
    }

    @Override
    @Transactional
    public CheckoutResponse checkout(Authentication auth, CheckoutRequest request) throws StripeException {
        Customer customer = customerRepository.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        PricePlan pricePlan = planRepository.findById(request.planId())
                .orElseThrow(() -> new NotFoundException("price plan not found"));

        CustomerSubscription subscription = subscriptionRepo.findByCustomerIdAndPricePlanId(
                customer.getId(), pricePlan.getId()
        ).orElse(
                CustomerSubscription.builder()
                        .customer(customer)
                        .pricePlan(pricePlan)
                        .startDate(Instant.now())
                        .nextBillingDate(processBillingDate(pricePlan.getBillingInterval()))
                        .subscriptionStatus(SubscriptionStatus.PAUSED)
                        .build()
        );

        subscription = subscriptionRepo.save(subscription);

        log.info("Subscription Id: {}", subscription.getId());
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                .setSuccessUrl("%s/pricing".formatted(frontendUrl))
                .setCancelUrl("%s/pricing".formatted(frontendUrl))
                .putMetadata("subscriptionId", subscription.getId().toString())
                .addLineItem(
                        SessionCreateParams.LineItem.builder()
                                .setQuantity(1L)
                                .setPrice(pricePlan.getStripePriceId())
                                .build()
                )
                .build();

        Session session = Session.create(params);
        return CheckoutResponse.builder().url(session.getUrl()).build();
    }

    @Override
    @Transactional
    public void processWebhook(Event event) {
        switch (event.getType()) {
            case "checkout.session.completed":
                log.info("[processWebhook] Checkout completed");
                handleCheckoutCompleted(event);
                break;
            case "invoice.create":
                log.info("[processWebhook] Invoice created");
                handleInvoiceCreated(event);
                break;
            case "invoice.paid":
            case "invoice.payment_succeeded":
                log.info("[processWebhook] Payment succeeded");
                handleInvoicePaymentSucceeded(event);
                break;
            case "invoice.payment_failed":
                log.info("[processWebhook] Payment failed");
                handleInvoicePaymentFailed(event);
                break;
            default:
                log.info("[processWebhook] Unhandled Stripe event: {}", event.getType());
        }
    }

    @Override
    @Transactional
    public void pauseSubscription(Authentication auth) {
        UUID userid = UUID.fromString(auth.getName());

        CustomerSubscription subscription = subscriptionRepo.findByCustomerIdAndSubscriptionStatusIn(
                userid, List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.PAUSED, SubscriptionStatus.PAST_DUE)
        ).orElseThrow(
                () -> new NotFoundException("Subscription not found")
        );

        if (subscription.getSubscriptionStatus() == SubscriptionStatus.PAUSED) return;

        Subscription updatedStripeSubscription = withRetry("pause-subscription", () -> {
            Subscription stripeSubscription = Subscription.retrieve(subscription.getStripeSubscriptionId());
            Map<String, Object> params = new HashMap<>();
            Map<String, Object> pauseCollection = new HashMap<>();
            pauseCollection.put("behavior", "mark_uncollectible");

            params.put("pause_collection", pauseCollection);

            return stripeSubscription.update(params);
        });

        subscription.setSubscriptionStatus(SubscriptionStatus.PAUSED);
        subscriptionRepo.save(subscription);
    }

    // TODO
    @Override
    public void cancelSubscription(Authentication auth) {
        UUID userid = UUID.fromString(auth.getName());

        CustomerSubscription subscription = subscriptionRepo.findByCustomerIdAndSubscriptionStatusIn(
                userid,
                List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.PAUSED,
                        SubscriptionStatus.TRIAL, SubscriptionStatus.PAST_DUE)
        ).orElseThrow(
                () -> new NotFoundException("Subscription not found")
        );

        Subscription cancelled = withRetry("cancel-subscription", () -> {
            Subscription stripeSubscription = Subscription.retrieve(subscription.getStripeSubscriptionId());
            return stripeSubscription.cancel();
        });

        subscription.setSubscriptionStatus(SubscriptionStatus.CANCELLED);
        subscription.setNextBillingDate(null);
        subscriptionRepo.save(subscription);
    }

    // TODO
    @Override
    public void resumeSubscription(Authentication auth) {
        UUID userid = UUID.fromString(auth.getName());

        CustomerSubscription subscription = subscriptionRepo.findByCustomerIdAndSubscriptionStatusIn(
                userid,
                List.of(SubscriptionStatus.PAUSED)
        ).orElseThrow(
                () -> new NotFoundException("Subscription not found")
        );

        Subscription update = withRetry("unpause-subscription", () -> {
            Subscription stripeSubscription = Subscription.retrieve(subscription.getStripeSubscriptionId());

            Map<String, Object> params = new HashMap<>();
            params.put("pause_collection", null);

            return stripeSubscription.update(params);
        });

        subscription.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
        subscriptionRepo.save(subscription);
    }

    private Instant processBillingDate(BillingInterval billingInterval) {
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);

        return switch (billingInterval) {
            case MONTHLY -> now.plusMonths(1).toInstant();
            case YEARLY -> now.plusYears(1).toInstant();
        };
    }

    private void handleCheckoutCompleted(Event event) {
        log.info("[handleCheckoutCompleted] received checkout event");
        JsonNode raw;

        try {
            raw = getRawData(event);
        } catch (Exception e) {
            log.error("[handleCheckoutCompleted] Failed to parse checkout session JSON: {}", e.getMessage());
            return;
        }

        String sessionId = jsonString(raw, "id");
        String stripeCustomerId = jsonString(raw, "customer");
        String stripeSubscriptionId = jsonString(raw, "subscription");
        String invoiceId = jsonString(raw, "invoice");
        String currency = jsonString(raw, "currency");
        Long paidAt = jsonLong(raw, "status_transitions", "paid_at");
        Map<String, String> metadata = MAPPER.convertValue(raw.path("metadata"), new TypeReference<>() {
        });

        log.debug("[handleCheckoutCompleted] deserialize complete sessionId: {}, stripeCustomerId: {}, stripeSubscriptionId: {}, invoiceId: {}, metadata: {}",
                sessionId, stripeCustomerId, stripeSubscriptionId, invoiceId, metadata);

        UUID subscriptionId = UUID.fromString(metadata.get("subscriptionId"));

        CustomerSubscription subscription = subscriptionRepo.findById(subscriptionId)
                .orElseThrow(() -> new NotFoundException("Subscription not found"));

        Customer customer = subscription.getCustomer();

        List<CustomerSubscription> existing =
                subscriptionRepo.findByCustomerIdAndStatusIn(
                        customer.getId(),
                        List.of(
                                SubscriptionStatus.ACTIVE,
                                SubscriptionStatus.PAUSED,
                                SubscriptionStatus.PAST_DUE
                        )
                );

        for (CustomerSubscription sub : existing) {
            sub.setSubscriptionStatus(SubscriptionStatus.CANCELLED);
        }

        customer.setStripeCustomerId(stripeCustomerId);

        subscription.setStripeSubscriptionId(stripeSubscriptionId);
        subscription.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
        subscription.setNextBillingDate(processBillingDate(subscription.getPricePlan().getBillingInterval()));
        subscription.setStartDate(Instant.now());

        Billing billing = new Billing();
        billing.setCustomerSubscription(subscription);
        billing.setCustomer(customer);
        billing.setCurrency(currency != null ? currency.toUpperCase() : "ZAR");
        billing.setStatus(BillingStatus.PAID);
        billing.setPaidAt(
                paidAt != null ? Instant.ofEpochSecond(paidAt) : Instant.now()
        );

        log.debug("[handleCheckoutCompleted] deserialize billing: {}", billing);
        if (invoiceId != null) {
            Invoice invoice = withRetry("retrieve-payment-intent", () ->
                    Invoice.retrieve(invoiceId)
            );
            billing.setStripeInvoiceId(invoiceId);

            Long amountPaid = invoice.getAmountPaid();
            billing.setAmount(amountPaid != null
                    ? BigDecimal.valueOf(amountPaid).movePointLeft(2)
                    : BigDecimal.ZERO);

            // payment intent from charges
            String paymentIntentId = null;
            Map<String, Object> chargeParams = new HashMap<>();
            chargeParams.put("invoice", invoiceId);
            chargeParams.put("limit", 1);

            ChargeCollection charges = withRetry("[handleCheckoutCompleted]retrieve-chargelist", () ->
                    Charge.list(chargeParams)
            );
            if (charges != null && !charges.getData().isEmpty()) {
                paymentIntentId = charges.getData().get(0).getPaymentIntent();
            }

            com.stripe.model.PaymentMethod pm = resolvePaymentMethodFromCharge(paymentIntentId);

            Billing managedBilling = billingRepository.save(billing);
            Hibernate.initialize(managedBilling.getPayments());

            Payment payment = Payment.builder()
                    .billing(managedBilling)
                    .stripePaymentIntentId(paymentIntentId)
                    .amount(managedBilling.getAmount())
                    .currency(managedBilling.getCurrency())
                    .status(PaymentStatus.SUCCESS)
                    .paidAt(managedBilling.getPaidAt())
                    .paymentMethod(pm != null ? extractPaymentMethod(pm) : null)
                    .cardBrand(pm != null ? extractCardBrand(pm) : null)
                    .cardLast4(pm != null ? extractCardLast4(pm) : null)
                    .build();

            managedBilling.setPaymentMethod(pm != null ? extractPaymentMethod(pm) : null);
            
            Hibernate.initialize(subscription.getBillings());
            managedBilling.getPayments().add(payment);
            subscription.getBillings().add(managedBilling);

            log.info("[handleCheckoutCompleted] deserializing complete billing: {}", billing);
        }

        subscriptionRepo.save(subscription);
        log.info("[handleCheckoutCompleted] Checkout completed and subscription activated for {}", subscriptionId);

        publisher.publishEvent(
                new TokenGrantEvent(
                        subscription.getCustomer().getId(),
                        subscription.getPricePlan().getId(),
                        subscription.getPricePlan().getTokens(),
                        subscription.getPricePlan().getBillingInterval()
                )
        );
    }

    private void handleInvoiceCreated(Event event) {
        log.info("[handleInvoiceCreated] Invoice created: {}", event);

        JsonNode raw;
        try {
            raw = getRawData(event);
        } catch (Exception e) {
            log.error("[handleInvoiceCreated] Failed to parse raw invoice json for event {}: {}",
                    event.getId(), e.getMessage());
            return;
        }

        String billingReason = jsonString(raw, "billing_reason");
        if ("subscription_create".equals(billingReason)) {
            log.info("[handleInvoicePaymentSucceeded] Skipping invoice.paid for subscription_create" +
                    " — handled by checkout.session.completed");
            return;
        }

        String stripeSubscriptionId = resolveSubscriptionId(raw);
        if (stripeSubscriptionId == null) {
            log.warn("[handleInvoicePaymentSucceeded] No subscription ID on invoice for event {}", event.getId());
            return;
        }

        CustomerSubscription subscription = subscriptionRepo.findByStripeSubscriptionId(stripeSubscriptionId)
                .orElseThrow(() -> new NotFoundException("Stripe customer subscription not"));

        log.debug("[handleInvoiceCreated] {} Invoice creation succeeded: {}", stripeSubscriptionId, subscription.getId());

        String invoiceId = jsonString(raw, "id");
        String currency = jsonString(raw, "currency");
        Long amountDue = jsonLong(raw, "amount_due");
        Billing billing = Billing.builder()
                .customerSubscription(subscription)
                .customer(subscription.getCustomer())
                .stripeInvoiceId(invoiceId)
                .amount(amountDue != null
                        ? BigDecimal.valueOf(amountDue).movePointLeft(2)
                        : BigDecimal.ZERO)
                .currency(currency != null ? currency.toUpperCase() : "ZAR")
                .status(BillingStatus.OPEN)
                .build();

        subscription.getBillings().add(billing);
        subscriptionRepo.save(subscription);
    }

    private void handleInvoicePaymentSucceeded(Event event) {
        log.info("[handleInvoicePaymentSucceeded] Invoice payment succeeded");

        JsonNode raw;
        try {
            raw = getRawData(event);
        } catch (Exception e) {
            log.warn("[handleInvoicePaymentSucceeded] Failed to parse raw invoice JSON for event {}: {}",
                    event.getId(), e.getMessage());
            return;
        }

        // first invoice on subscription creation is handled by checkout.session.completed
        String billingReason = jsonString(raw, "billing_reason");
        if ("subscription_create".equals(billingReason)) {
            log.info("[handleInvoicePaymentSucceeded] Skipping invoice.paid for subscription_create " +
                    "— handled by checkout.session.completed");
            return;
        }

        String stripeSubscriptionId = resolveSubscriptionId(raw);
        if (stripeSubscriptionId == null) {
            log.warn("[handleInvoicePaymentSucceeded] No subscription ID on invoice for event {}", event.getId());
            return;
        }

        CustomerSubscription subscription = subscriptionRepo
                .findByStripeSubscriptionId(stripeSubscriptionId)
                .orElseThrow(() -> new NotFoundException("Subscription not found"));

        log.debug("[handleInvoicePaymentSucceeded] {} Invoice payment succeeded, subscriptionId={}",
                subscription.getCustomer().getId(), stripeSubscriptionId);

        String invoiceId = jsonString(raw, "id");
        String paymentIntentId = resolvePaymentIntentId(raw);
        Long amountPaid = jsonLong(raw, "amount_paid");
        Long paidAt = jsonLong(raw, "status_transitions", "paid_at");
        String currency = jsonString(raw, "currency");

        com.stripe.model.PaymentMethod pm = resolvePaymentMethodFromCharge(paymentIntentId);
        CardBrand cardBrand = extractCardBrand(pm);
        String cardLast4 = extractCardLast4(pm);
        PaymentMethod paymentMethod = extractPaymentMethod(pm);

        log.info("[handleInvoicePaymentSucceeded] Resolved paymentIntentId: {}", paymentIntentId);
        log.info("[handleInvoicePaymentSucceeded] Resolved cardBrand: {}", cardBrand);
        log.info("[handleInvoicePaymentSucceeded] Resolved cardLast4: {}", cardLast4);

        Billing billing = Billing.builder()
                .customerSubscription(subscription)
                .customer(subscription.getCustomer())
                .stripeInvoiceId(invoiceId)
                .amount(amountPaid != null
                        ? BigDecimal.valueOf(amountPaid).movePointLeft(2)
                        : BigDecimal.ZERO
                )
                .currency(currency != null ? currency.toUpperCase() : "ZAR")
                .status(BillingStatus.PAID)
                .paidAt(paidAt != null
                        ? Instant.ofEpochSecond(paidAt)
                        : Instant.now()
                )
                .paymentMethod(paymentMethod)
                .build();

        Payment payment = Payment.builder()
                .billing(billing)
                .stripePaymentIntentId(paymentIntentId)
                .amount(billing.getAmount())
                .currency(billing.getCurrency())
                .status(PaymentStatus.SUCCESS)
                .paidAt(billing.getPaidAt())
                .paymentMethod(paymentMethod)
                .cardLast4(cardLast4)
                .cardBrand(cardBrand)
                .build();

        billing.getPayments().add(payment);
        subscription.getBillings().add(billing);
        subscription.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
        subscriptionRepo.save(subscription);

        publisher.publishEvent(
                new TokenGrantEvent(
                        subscription.getCustomer().getId(),
                        subscription.getPricePlan().getId(),
                        subscription.getPricePlan().getTokens(),
                        subscription.getPricePlan().getBillingInterval()
                )
        );
    }

    private void handleInvoicePaymentFailed(Event event) {
        log.info("[handleInvoicePaymentFailed] Invoice payment failed");

        JsonNode raw;
        try {
            raw = getRawData(event);
            System.out.println(raw.toString());
        } catch (Exception e) {
            log.warn("[handleInvoicePaymentFailed] Failed to parse raw invoice JSON for event {}: {}", event.getId(), e.getMessage());
            return;
        }

        String stripeSubscriptionId = resolveSubscriptionId(raw);
        log.info("[handleInvoicePaymentFailed] Resolved subscriptionId: {}", stripeSubscriptionId);
        log.debug("[handleInvoicePaymentFailed] Raw payload: {}", raw);

        log.debug("[handleInvoicePaymentFailed] subscription: {} failed", stripeSubscriptionId);
        subscriptionRepo.findAll().forEach(subscription -> {
            log.debug("[handleInvoicePaymentFailed] Found subscription: {}", subscription);
        });
        CustomerSubscription subscription = subscriptionRepo
                .findByStripeSubscriptionId(stripeSubscriptionId)
                .orElseThrow(() -> new NotFoundException("Subscription not found"));

        log.debug("[handleInvoicePaymentFailed] {} Invoice payment failed, subscriptionId={}",
                subscription.getCustomer().getId(), stripeSubscriptionId);

        subscription.setSubscriptionStatus(SubscriptionStatus.CANCELLED);

        String paymentIntentId = resolvePaymentIntentId(raw);
        Long amountDue = jsonLong(raw, "amount_due");

        Billing billing = new Billing();
        billing.setCustomerSubscription(subscription);
        billing.setCustomer(subscription.getCustomer());
        billing.setStripeInvoiceId(jsonString(raw, "id"));
        billing.setAmount(amountDue != null
                ? BigDecimal.valueOf(amountDue).movePointLeft(2)
                : BigDecimal.ZERO);
        billing.setCurrency("zar");
        billing.setStatus(BillingStatus.PAST_DUE);  // not PAID, not OPEN

        Payment payment = Payment.builder()
                .billing(billing)
                .stripePaymentIntentId(paymentIntentId)
                .amount(billing.getAmount())
                .currency(billing.getCurrency())
                .status(PaymentStatus.FAILED)
                .build();

        billing.getPayments().add(payment);
        subscription.getBillings().add(billing);
        subscriptionRepo.save(subscription);
    }

    /**
     *
     * STRIPE HELPER METHODS
     *
     **/
    private String resolveSubscriptionId(JsonNode raw) {
        // clover+: subscription lives under parent.subscription_details.subscription
        JsonNode parent = raw.path("parent");
        if (!parent.isMissingNode()) {
            String subId = jsonString(parent.path("subscription_details"), "subscription");
            if (subId != null) return subId;
        }
        // legacy fallback: top-level subscription field
        return jsonString(raw, "subscription");
    }

    private String resolvePaymentIntentId(JsonNode raw) {
        // Try legacy top-level field first
        String piId = jsonString(raw, "payment_intent");
        if (piId != null) return piId;

        String invoiceId = jsonString(raw, "id");
        if (invoiceId != null) {
            Map<String, Object> params = new HashMap<>();
            params.put("invoice", invoiceId);
            params.put("limit", 1);

            ChargeCollection charges = withRetry("[resolvePaymentIntentId] fetch-charges", () ->
                    Charge.list(params)
            );
            if (charges != null && !charges.getData().isEmpty()) {
                return charges.getData().get(0).getPaymentIntent();
            }
        }
        return null;
    }

    private PaymentMethod extractPaymentMethod(com.stripe.model.PaymentMethod pm) {
        if (pm == null) return null;
        return switch (pm.getType().toLowerCase()) {
            case "card" -> PaymentMethod.CARD;
            case "paypal" -> PaymentMethod.PAYPAL;
            case "link" -> PaymentMethod.LINK;
            case "ach_credit_transfer", "bank_transfer" -> PaymentMethod.BANK_TRANSFER;
            case "wallet", "digital_wallet" -> PaymentMethod.DIGITAL_WALLET;
            default -> throw new IllegalArgumentException("Unknown payment method type: " + pm.getType());
        };

    }

    private com.stripe.model.PaymentMethod resolvePaymentMethodFromCharge(String paymentIntentId) {
        if (paymentIntentId == null) return null;
        // Expand payment_method so it's populated on the PaymentIntent
        PaymentIntentRetrieveParams params = PaymentIntentRetrieveParams.builder()
                .addExpand("payment_method")
                .build();

        PaymentIntent pi = withRetry("[resolvePaymentMethodFromCharge] retrieve-payment-intent", () ->
                PaymentIntent.retrieve(paymentIntentId, params, null)
        );

        log.info("[resolvePaymentMethodFromCharge] PaymentIntent {}: status={}, payment_method={}",
                paymentIntentId, pi.getStatus(), pi.getPaymentMethod());

        String pmId = pi.getPaymentMethod();
        if (pmId == null) return null;
        return withRetry("[resolvePaymentMethodFromCharge] retrieve-payment-method", () ->
                com.stripe.model.PaymentMethod.retrieve(pmId)
        );
    }

    private CardBrand extractCardBrand(com.stripe.model.PaymentMethod pm) {
        if (pm == null || pm.getCard() == null) return null;
        return switch (pm.getCard().getBrand().toLowerCase()) {
            case "visa" -> CardBrand.VISA;
            case "mastercard" -> CardBrand.MASTERCARD;
            default -> throw new IllegalArgumentException("Unknown card brand: " + pm.getCard().getBrand());
        };
    }

    private String extractCardLast4(com.stripe.model.PaymentMethod pm) {
        if (pm == null || pm.getCard() == null) return null;
        return pm.getCard().getLast4();
    }

    /**
     * JSON Helpers
     *
     */
    private JsonNode getRawData(Event event) {
        try {
            return MAPPER.readTree(event.getData().toJson()).path("object");
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Stripe event JSON", e);
        }
    }

    private String jsonString(JsonNode node, String field) {
        JsonNode el = node.get(field);
        return (el != null && !el.isNull()) ? el.asText() : null;
    }

    private Long jsonLong(JsonNode node, String... fields) {
        JsonNode current = node;
        for (String field : fields) {
            if (current == null || current.isNull()) return null;
            current = current.get(field);
        }
        return (current != null && !current.isNull()) ? current.asLong() : null;
    }
}