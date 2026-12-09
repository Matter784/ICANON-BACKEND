package com.icanon.backend.tokens.service;

import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.tokens.dto.TokenGrantEvent;
import com.icanon.backend.tokens.dto.TokenTransactionDto;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public interface TokenService {
    long BASE_AI_USAGE = 2200L;
    long UPSCALE_MULTIPLIER = 4L;

    void debitImageProcess(UUID customerId, UUID imageId, int width, int height, boolean upscale);

    void refundImageProcess(UUID customerId, UUID imageId, boolean upscale);

    void initiateAiTokenTransaction(Long searchId, UUID customerId, String message);

    void completeAiTokenTransaction(Long searchId, UUID customerId, String message, long amount);

    void refundAiTokenTransaction(Long searchId, UUID customerId, String message);

    void tokenGrant(TokenGrantEvent event);

    PaginatedResponse<TokenTransactionDto> getTransactions(Authentication auth, int page, int size);
}
