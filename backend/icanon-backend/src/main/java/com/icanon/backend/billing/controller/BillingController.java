package com.icanon.backend.billing.controller;

import com.icanon.backend.billing.dto.BillingDto;
import com.icanon.backend.billing.dto.InvoiceDto;
import com.icanon.backend.billing.service.BillingService;
import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.utility.annotations.CommonApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@Tag(name = "Billing")
@RequiredArgsConstructor
@RequestMapping("/api/billing")
public class BillingController {

    private final BillingService billingService;

    @GetMapping
    @CommonApiResponses
    @Operation(description = "get all of a customer's billing info")
    public ResponseEntity<PaginatedResponse<BillingDto>> getAllBillingInfo(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size
    ) {
        log.debug("customer {} requested page: {}, size: {} of billing info", auth.getName(), page, size);
        return ResponseEntity.ok(billingService.getAllBillings(auth, page, size));
    }

    @GetMapping("/{billingId}")
    @CommonApiResponses
    public ResponseEntity<InvoiceDto> getBillingInfo(
            Authentication auth,
            @PathVariable("billingId") String billingId
    ) {
        log.debug("customer {} requested an invoice for billingId: {}", auth.getName(), billingId);
        return ResponseEntity.ok(billingService.getInvoice(auth, billingId));
    }
}
