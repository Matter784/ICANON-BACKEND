package com.icanon.backend.service;

import com.icanon.backend.tokens.dto.TokenGrantEvent;
import com.icanon.backend.tokens.service.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class TokenEventListener {
    private final TokenService tokenService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void tokenGrant(TokenGrantEvent event) {
        tokenService.tokenGrant(event);
    }
}
