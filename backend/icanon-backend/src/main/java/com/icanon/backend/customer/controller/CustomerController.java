package com.icanon.backend.customer.controller;

import com.icanon.backend.customer.dto.CustomerDto;
import com.icanon.backend.customer.dto.CustomerRequest;
import com.icanon.backend.customer.service.CustomerService;
import com.icanon.backend.utility.annotations.CommonApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@Tag(name = "Customers")
@RequiredArgsConstructor
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/me")
    @Operation(summary = "ping for customer details")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "customer details returned",
                    content = @Content(schema = @Schema(implementation = CustomerDto.class))
            )
    })
    public ResponseEntity<CustomerDto> me(Authentication auth) {
        log.debug("{} pinged for CustomerController", auth.getName());
        return ResponseEntity.ok(customerService.me(auth));
    }

    @PutMapping("/me")
    @Operation(summary = "update customer")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "customer updated",
                    content = @Content(schema = @Schema(implementation = CustomerDto.class))
            )
    })
    public ResponseEntity<CustomerDto> updateMe(Authentication auth, @Validated @RequestBody CustomerRequest request) {
        log.debug("{} update request", auth.getName());

        CustomerDto response = customerService.update(auth, request);

        log.debug("{} updated", auth.getName());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/me")
    @Operation(summary = "delete profile")
    @CommonApiResponses
    public ResponseEntity<?> deleteMe(Authentication auth) {
        log.debug("{} delete request", auth.getName());

        customerService.delete(auth);

        return ResponseEntity.ok().build();
    }
}
