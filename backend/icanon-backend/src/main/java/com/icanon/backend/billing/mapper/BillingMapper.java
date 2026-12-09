package com.icanon.backend.billing.mapper;

import com.icanon.backend.billing.dto.BillingDto;
import com.icanon.backend.billing.dto.InvoiceDto;
import com.icanon.backend.billing.entity.Billing;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface BillingMapper {

    @Mappings({
            @Mapping(target = "billing_id", source = "id", qualifiedByName = "uuidToString"),
            @Mapping(target = "amount", source = "amount", qualifiedByName = "bigDecimalToDouble"),
            @Mapping(target = "status", source = "status", qualifiedByName = "enumToString"),
            @Mapping(target = "payment_method", source = "paymentMethod", qualifiedByName = "enumToString"),
            @Mapping(target = "paid_at", source = "paidAt"),
            @Mapping(target = "created_at", source = "createdAt"),
            @Mapping(target = "stripe_invoice_id", source = "stripeInvoiceId")
    })
    BillingDto toBillingDto(Billing billing);

    @Mappings({
            @Mapping(target = "billing_id", source = "id", qualifiedByName = "uuidToString"),
            @Mapping(target = "customer_subscription_id", source = "customerSubscription.id", qualifiedByName = "uuidToString"),
            @Mapping(target = "amount", source = "amount", qualifiedByName = "bigDecimalToDouble"),
            @Mapping(target = "status", source = "status", qualifiedByName = "enumToString"),
            @Mapping(target = "paid_at", source = "paidAt"),
            @Mapping(target = "stripe_invoice_id", source = "stripeInvoiceId")
    })
    InvoiceDto toInvoiceDto(Billing billing);

    @Named("uuidToString")
    static String uuidToString(UUID id) {
        return id != null ? id.toString() : null;
    }

    @Named("bigDecimalToDouble")
    static Double bigDecimalToDouble(BigDecimal bigDecimal) {
        return bigDecimal != null ? bigDecimal.doubleValue() : null;
    }

    @Named("enumToString")
    static String enumToString(Enum<?> e) {
        return e != null ? e.name() : null;
    }
}
