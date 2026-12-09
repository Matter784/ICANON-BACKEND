package com.icanon.backend.subscription_plan.service;

import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.customer.repository.CustomerRepository;
import com.icanon.backend.customer_subscription.repository.CustomerSubscriptionRepository;
import com.icanon.backend.price_plan.dto.PricePlanDto;
import com.icanon.backend.price_plan.dto.PricePlanRequest;
import com.icanon.backend.price_plan.entity.BillingInterval;
import com.icanon.backend.price_plan.entity.PricePlan;
import com.icanon.backend.price_plan.repository.PricePlanRepository;
import com.icanon.backend.subscription_plan.dto.SubscriptionPlanDto;
import com.icanon.backend.subscription_plan.dto.SubscriptionPlanRequest;
import com.icanon.backend.subscription_plan.entity.SubscriptionPlan;
import com.icanon.backend.subscription_plan.repository.SubscriptionPlanRepository;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Price;
import com.stripe.model.Product;
import com.stripe.param.PriceCreateParams;
import com.stripe.param.PriceUpdateParams;
import com.stripe.param.ProductCreateParams;
import com.stripe.param.ProductUpdateParams;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.icanon.backend.utility.stripe.StripeOperations.withRetry;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionPlanServiceImpl implements SubscriptionPlanService {

    @Value("${stripe.secret.key}")
    private String secretKey;

    private final CustomerRepository customerRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final PricePlanRepository pricePlanRepository;
    private final CustomerSubscriptionRepository customerSubscriptionRepository;

    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
    }

    @Override
    @Transactional
    public void createSubscriptionPlan(Authentication auth, SubscriptionPlanRequest request) {
        if (!customerRepository.existsById(UUID.fromString(auth.getName())))
            throw new NotFoundException("Customer not found");

        SubscriptionPlan subscriptionPlan = SubscriptionPlan.builder()
                .name(request.name())
                .description(request.description())
                .build();

        log.debug("Creating subscription plan {}", subscriptionPlan.getPricePlans());

        log.debug("Adding price plans {} to subscription {}", request.pricePlans().size(), subscriptionPlan.getName());
        addPricePlans(subscriptionPlan, request.pricePlans());

        subscriptionPlanRepository.save(subscriptionPlan);
    }

    @Override
    public List<SubscriptionPlanDto> getPlans() {

        List<SubscriptionPlanDto> plans = subscriptionPlanRepository.getAll();

        List<Long> ids = plans.stream()
                .map(SubscriptionPlanDto::subscription_id)
                .toList();

        List<PricePlanDto> prices = pricePlanRepository.findBySubscriptionPlanIds(ids);
        log.debug("Retrieved price plans: {}", prices);

        Map<Long, List<PricePlanDto>> grouped = prices.stream()
                .collect(Collectors.groupingBy(PricePlanDto::subscription_id));
        log.debug("Retrieved price plans: {}", grouped);
        return plans.stream()
                .map(plan -> new SubscriptionPlanDto(
                        plan.subscription_id(),
                        plan.name(),
                        plan.description(),
                        grouped.getOrDefault(
                                plan.subscription_id(),
                                List.of()
                        )
                ))
                .toList();
    }

    @Override
    @Transactional
    public void deleteSubscriptionPlan(Authentication auth, Long id) {
        SubscriptionPlan subscriptionPlan = subscriptionPlanRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Subscription plan not found"));

        for (PricePlan pricePlan : subscriptionPlan.getPricePlans()) {
            deactivateStripePricePlan(pricePlan);
            deleteCustomerSubscriptions(pricePlan);
        }

        subscriptionPlanRepository.deleteById(id);
    }

    private void addPricePlans(SubscriptionPlan subscriptionPlan, List<PricePlanRequest> pricePlanRequests) {

        for (PricePlanRequest planRequest : pricePlanRequests) {

            Product product = withRetry("create-product", () -> Product.create(
                    ProductCreateParams.builder()
                            .setName(planRequest.name())
                            .setDescription(planRequest.description())
                            .build()
            ));

            log.debug("Adding {} stripe product to stripe price", product.getId());
            Price price = withRetry("create-price", () -> Price.create(
                    PriceCreateParams.builder()
                            .setProduct(product.getId())
                            .setUnitAmount(planRequest.priceInCents())
                            .setCurrency("zar")
                            .setRecurring(
                                    PriceCreateParams.Recurring.builder()
                                            .setInterval(
                                                    PriceCreateParams
                                                            .Recurring
                                                            .Interval.
                                                            valueOf(
                                                                    planRequest.billingInterval().toUpperCase()
                                                            )
                                            )
                                            .build()
                            )
                            .build()
            ));

            log.debug("Adding {} stripe price to price price plan {}", price.getId(), planRequest.name());
            PricePlan plan = PricePlan.builder()
                    .name(planRequest.name())
                    .description(planRequest.description())
                    .subscriptionPlan(subscriptionPlan)
                    .price(BigDecimal.valueOf(planRequest.priceInCents()).movePointLeft(2))
                    .billingInterval(mapBillingInterval(planRequest.billingInterval()))
                    .tokens(planRequest.tokens())
                    .stripePriceId(price.getId())
                    .build();

            subscriptionPlan.getPricePlans().add(plan);
        }
    }

    private BillingInterval mapBillingInterval(String interval) {
        return switch (interval) {
            case "month" -> BillingInterval.MONTHLY;
            case "year" -> BillingInterval.YEARLY;
            default -> throw new IllegalArgumentException("Invalid billing interval " + interval);
        };
    }

    private void deactivateStripePricePlan(PricePlan pricePlan) {
        try {
            Price stripePrice = Price.retrieve(pricePlan.getStripePriceId());

            stripePrice.update(
                    PriceUpdateParams.builder()
                            .setActive(false)
                            .build()
            );

            String productId = stripePrice.getProduct();

            Product product = Product.retrieve(productId)
                    .update(ProductUpdateParams.builder()
                            .setActive(false)
                            .build()
                    );
        } catch (StripeException e) {
            throw new RuntimeException(e);
        }
    }

    private void deleteCustomerSubscriptions(PricePlan pricePlan) {
        customerSubscriptionRepository.deleteAllByPricePlanId(pricePlan.getId());
    }
}
