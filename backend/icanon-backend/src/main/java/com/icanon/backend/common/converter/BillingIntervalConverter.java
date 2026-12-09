package com.icanon.backend.common.converter;

import com.icanon.backend.price_plan.entity.BillingInterval;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class BillingIntervalConverter implements AttributeConverter<BillingInterval,Integer> {
    @Override
    public Integer convertToDatabaseColumn(BillingInterval attribute) {
        return (attribute != null) ? attribute.getMonths() : null;
    }

    @Override
    public BillingInterval convertToEntityAttribute(Integer attribute) {
        return (attribute != null) ? BillingInterval.fromValue(attribute) : null;
    }
}
