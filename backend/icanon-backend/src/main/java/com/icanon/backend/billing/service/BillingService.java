package com.icanon.backend.billing.service;

import com.icanon.backend.billing.dto.BillingDto;
import com.icanon.backend.billing.dto.InvoiceDto;
import com.icanon.backend.common.records.PaginatedResponse;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public interface BillingService {
    PaginatedResponse<BillingDto> getAllBillings(Authentication auth, int page, int size);
    InvoiceDto getInvoice(Authentication auth, String billingId);
}
