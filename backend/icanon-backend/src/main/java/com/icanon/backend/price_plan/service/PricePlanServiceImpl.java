package com.icanon.backend.price_plan.service;

import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.customer_subscription.repository.CustomerSubscriptionRepository;
import com.icanon.backend.price_plan.entity.PricePlan;
import com.icanon.backend.price_plan.repository.PricePlanRepository;
import com.icanon.backend.subscription_plan.repository.SubscriptionPlanRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.Price;
import com.stripe.model.Product;
import com.stripe.param.PriceUpdateParams;
import com.stripe.param.ProductUpdateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PricePlanServiceImpl implements PricePlanService {

    private final PricePlanRepository pricePlanRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final CustomerSubscriptionRepository customerSubscriptionRepository;

    @Override
    @Transactional
    public void deletePricePlan(Authentication auth, Long id) {
        PricePlan pricePlan = pricePlanRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("PricePlan not found"));

        Long subscriptionPlanId = pricePlan.getSubscriptionPlan().getId();

        deactivateStripePricePlan(pricePlan);
        deleteCustomerSubscriptions(pricePlan);
        pricePlanRepository.delete(pricePlan);

        subscriptionPlanRepository.deleteIfNoPricePlan(subscriptionPlanId);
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
