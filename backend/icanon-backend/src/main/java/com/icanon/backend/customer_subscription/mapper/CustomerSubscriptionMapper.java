package com.icanon.backend.customer_subscription.mapper;

import com.icanon.backend.customer_subscription.dto.CustomerSubscriptionDto;
import com.icanon.backend.customer_subscription.entity.CustomerSubscription;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CustomerSubscriptionMapper {

    @Mapping(target = "customer_subscription_id", source = "id")
    @Mapping(target = "plan_id", source = "pricePlan.id")
    @Mapping(target = "plan_name", source = "pricePlan.subscriptionPlan.name")
    @Mapping(target = "start_date", source = "startDate")
    @Mapping(target = "next_billing_date", source = "nextBillingDate")
    @Mapping(target = "status", source = "subscriptionStatus")
    CustomerSubscriptionDto toDto(CustomerSubscription customerSub);
}
