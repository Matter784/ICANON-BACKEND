package com.icanon.backend.tokens.service;

import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.price_plan.entity.BillingInterval;
import com.icanon.backend.tokens.dto.TokenGrantEvent;
import com.icanon.backend.tokens.dto.TokenTransactionDto;
import com.icanon.backend.tokens.entity.*;
import com.icanon.backend.tokens.repository.TokenTransactionRepository;
import com.icanon.backend.tokens.repository.TokenWalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final TokenTransactionRepository transactionRepository;
    private final TokenWalletRepository walletRepository;

    @Override
    public PaginatedResponse<TokenTransactionDto> getTransactions(Authentication auth, int page, int size) {
        UUID customerId = UUID.fromString(auth.getName());
        log.info("Customer {} getting token transactions", customerId);

        Page<TokenTransactionDto> transactionPage = transactionRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId, PageRequest.of(page, size));


        log.debug("Customer {} retrieved {} token transacions", customerId, transactionPage.getNumberOfElements());
        return PaginatedResponse.<TokenTransactionDto>builder()
                .content(transactionPage.getContent())
                .page(transactionPage.getNumber())
                .size(transactionPage.getSize())
                .totalElements((int) transactionPage.getTotalElements())
                .totalPages(transactionPage.getTotalPages())
                .build();
    }

    @Override
    @Transactional
    public void debitImageProcess(UUID customerId, UUID imageId, int width, int height, boolean upscale) {
        TokenWallet wallet = walletRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new NotFoundException("Wallet not found"));

        long cost = (!upscale) ? calculateTokens(width, height) : calculateTokens(width, height) * UPSCALE_MULTIPLIER;
        wallet.debit(cost);

        ReferenceType referenceType = (!upscale) ? ReferenceType.IMAGE_PROCESS : ReferenceType.IMAGE_UPSCALE;
        String description = (!upscale)
                ? "processing a %d x %d image".formatted(width, height)
                : "upscaling a %d x %d image".formatted(width, height);

        TokenTransaction transaction = TokenTransaction.builder()
                .type(TransactionType.DEBIT)
                .referenceType(referenceType)
                .referenceId(imageId.toString())
                .amount(cost)
                .wallet(wallet)
                .balanceAfter(wallet.getAvailableTokens())
                .description(description)
                .build();

        wallet.getTransactions().add(transaction);

        walletRepository.save(wallet);
    }

    @Override
    @Transactional
    public void refundImageProcess(UUID customerId, UUID imageId, boolean upscale) {
        TokenWallet wallet = walletRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new NotFoundException("Wallet not found"));

        ReferenceType referenceType = (!upscale) ? ReferenceType.IMAGE_PROCESS : ReferenceType.IMAGE_UPSCALE;
        String description = (!upscale) ? "image %s processing failed" : "image %s upscaling  failed";
        TokenTransaction debited = transactionRepository.findByWalletIdAndReferenceIdAndReferenceTypeAndType(
                wallet.getId(), imageId.toString(), referenceType, TransactionType.DEBIT
        ).orElseThrow(() -> new NotFoundException("Token Transaction not found"));

        wallet.credit(debited.getAmount());
        TokenTransaction refund = TokenTransaction.builder()
                .referenceId(imageId.toString())
                .amount(debited.getAmount())
                .wallet(wallet)
                .balanceAfter(wallet.getAvailableTokens())
                .referenceType(referenceType)
                .type(TransactionType.REFUND)
                .description(description)
                .build();

        wallet.getTransactions().add(refund);
        walletRepository.save(wallet);
    }

    @Override
    @Transactional
    public void initiateAiTokenTransaction(Long searchId, UUID customerId, String message) {
        TokenWallet wallet = walletRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new NotFoundException("Wallet not found"));

        wallet.debit(BASE_AI_USAGE);
        TokenTransaction tx = TokenTransaction.builder()
                .wallet(wallet)
                .type(TransactionType.DEBIT)
                .referenceType(ReferenceType.AI_AGENT)
                .referenceId(searchId.toString())
                .description("Ai Image search for message: %s".formatted(message))
                .amount(BASE_AI_USAGE)
                .balanceAfter(wallet.getAvailableTokens())
                .build();

        wallet.getTransactions().add(tx);
        walletRepository.save(wallet);
        log.info("Initiate AI token transaction for {}, type {}, amount {}", tx.getReferenceId(), tx.getType(), tx.getAmount());
    }

    @Override
    @Transactional
    public void completeAiTokenTransaction(Long searchId, UUID customerId, String message, long actualUsage) {
        TokenWallet wallet = walletRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new NotFoundException("Wallet not found"));

        long diff = BASE_AI_USAGE - actualUsage;
        if (diff == 0) return;

        if (diff < 0) wallet.debit(Math.abs(diff));
        else if (diff > 0) wallet.credit(diff);

        TokenTransaction tx = TokenTransaction.builder()
                .wallet(wallet)
                .type((diff > 0) ? TransactionType.ADJUSTMENT_CREDIT : TransactionType.ADJUSTMENT_DEBIT)
                .referenceType(ReferenceType.AI_AGENT)
                .referenceId(searchId.toString())
                .description("Ai Image search for message: %s".formatted(message))
                .amount(Math.abs(diff))
                .balanceAfter(wallet.getAvailableTokens())
                .build();

        wallet.getTransactions().add(tx);
        walletRepository.save(wallet);
        log.info("Completed AI token transaction for {}, type {}, amount {}", tx.getReferenceId(), tx.getType(), tx.getAmount());
    }

    @Override
    @Transactional
    public void refundAiTokenTransaction(Long searchId, UUID customerId, String message) {
        TokenWallet wallet = walletRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new NotFoundException("Wallet not found"));

        wallet.credit(BASE_AI_USAGE);
        TokenTransaction tx = TokenTransaction.builder()
                .wallet(wallet)
                .type(TransactionType.ADJUSTMENT_CREDIT)
                .referenceType(ReferenceType.AI_AGENT)
                .referenceId(searchId.toString())
                .description("Refund: Ai Image search for message: %s".formatted(message))
                .amount(BASE_AI_USAGE)
                .balanceAfter(wallet.getAvailableTokens())
                .build();

        wallet.getTransactions().add(tx);
        walletRepository.save(wallet);
        log.info("Refund AI token transaction for {}, type {}", tx.getReferenceId(), tx.getType());
    }

    @Override
    @Transactional
    public void tokenGrant(TokenGrantEvent event) {
        log.info("[tokenGrant] token grant event received: {}", event);
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        Instant expiresAt = (event.interval() == BillingInterval.MONTHLY) ?
                now.plusMonths(1).toInstant() :
                now.plusYears(1).toInstant();

        TokenWallet wallet = walletRepository.findByCustomerIdForUpdate(event.customerId())
                .orElseGet(() -> {
                    TokenWallet w = new TokenWallet();
                    w.setCustomerId(event.customerId());
                    w.setAvailableTokens(0L);
                    w.setExpiresAt(expiresAt);
                    return w;
                });

        if (wallet.getId() == null) {
            walletRepository.saveAndFlush(wallet);
        }

        wallet.setAvailableTokens(event.amount());
        TokenTransaction transaction = TokenTransaction.builder()
                .type(TransactionType.CREDIT)
                .referenceType(ReferenceType.SUBSCRIPTION)
                .referenceId(event.planId().toString())
                .amount(event.amount())
                .wallet(wallet)
                .balanceAfter(wallet.getAvailableTokens())
                .description("Grant from subscription")
                .build();

        wallet.getTransactions().add(transaction);
        walletRepository.save(wallet);
        log.info("[tokenGrant] customer {} credited {} tokens", event.customerId(), event.amount());
    }

    private long calculateTokens(int width, int height) {
        if (width <= 640 && height <= 480) return ResolutionTier.SD_480P.getTokens();
        if (width <= 1280 && height <= 720) return ResolutionTier.HD_720P.getTokens();
        if (width <= 1920 && height <= 1080) return ResolutionTier.FULL_HD_1080P.getTokens();
        if (width <= 2560 && height <= 1440) return ResolutionTier.QHD_1440P.getTokens();
        if (width <= 3840 && height <= 2160) return ResolutionTier.UHD_4K.getTokens();
        return ResolutionTier.ULTRA.getTokens();
    }
}
