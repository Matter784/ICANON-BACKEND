package com.icanon.backend.billing.service;

import com.icanon.backend.billing.dto.BillingDto;
import com.icanon.backend.billing.dto.InvoiceDto;
import com.icanon.backend.billing.entity.Billing;
import com.icanon.backend.billing.mapper.BillingMapper;
import com.icanon.backend.billing.repository.BillingRepository;
import com.icanon.backend.common.custom_exception.AccessDeniedException;
import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingServiceImpl implements BillingService {
    private final CustomerRepository customerRepository;
    private final BillingRepository billingRepository;
    private final BillingMapper billingMapper;

    @Override
    public PaginatedResponse<BillingDto> getAllBillings(Authentication auth, int page, int size) {

        UUID customerId = UUID.fromString(auth.getName());

        log.debug("get CustomerId: {} billing info", customerId);

        if (!customerRepository.existsById(customerId)) {
            throw new NotFoundException("Customer not found");
        }

        Page<Billing> billingsPage = billingRepository.findByCustomerId(customerId, PageRequest.of(page, size));

        List<BillingDto> billingDtos = billingsPage
                .stream()
                .map(billingMapper::toBillingDto)
                .toList();


        log.debug("get CustomerId: {} billing info: {}", customerId, billingDtos);
        return PaginatedResponse.<BillingDto>builder()
                .content(billingDtos)
                .page(billingsPage.getNumber())
                .size(billingsPage.getSize())
                .totalElements((int) billingsPage.getTotalElements())
                .totalPages(billingsPage.getTotalPages())
                .build();
    }

    @Override
    public InvoiceDto getInvoice(Authentication auth, String billingId) {
        UUID customerId = UUID.fromString(auth.getName());
        UUID billingUuid = UUID.fromString(billingId);

        if (!customerRepository.existsById(UUID.fromString(auth.getName()))) {
            throw new NotFoundException("Customer not found");
        }

        Billing billing = billingRepository.findById(billingUuid)
                .orElseThrow(() -> new NotFoundException("Billing not found"));

        if (!billing.getCustomerSubscription().getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("Billing does not belong to this customer");
        }

        return billingMapper.toInvoiceDto(billing);
    }
}
