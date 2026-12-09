package com.icanon.backend.tokens.controller;

import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.tokens.dto.TokenTransactionDto;
import com.icanon.backend.tokens.service.TokenService;
import com.icanon.backend.utility.annotations.CommonApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@Tag(name = "Tokens")
@RequiredArgsConstructor
@RequestMapping("/api/tokens")
public class TokenController {

    private final TokenService tokenService;

    @GetMapping
    @CommonApiResponses
    @Operation(summary = "get token transactions")
    public ResponseEntity<PaginatedResponse<TokenTransactionDto>> getTransactions(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size
    ) {
        return ResponseEntity.ok(tokenService.getTransactions(auth, page, size));
    }
}
