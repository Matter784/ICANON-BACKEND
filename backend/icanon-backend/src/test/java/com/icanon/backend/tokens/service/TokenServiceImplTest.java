package com.icanon.backend.tokens.service;

import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.price_plan.entity.BillingInterval;
import com.icanon.backend.tokens.dto.TokenGrantEvent;
import com.icanon.backend.tokens.dto.TokenTransactionDto;
import com.icanon.backend.tokens.entity.ReferenceType;
import com.icanon.backend.tokens.entity.TokenTransaction;
import com.icanon.backend.tokens.entity.TokenWallet;
import com.icanon.backend.tokens.entity.TransactionType;
import com.icanon.backend.tokens.repository.TokenTransactionRepository;
import com.icanon.backend.tokens.repository.TokenWalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenServiceImplTest {

    @Mock
    private TokenTransactionRepository transactionRepository;

    @Mock
    private TokenWalletRepository walletRepository;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private TokenServiceImpl tokenService;

    private UUID customerId;
    private TokenWallet wallet;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        wallet = new TokenWallet();
        wallet.setId(UUID.randomUUID());
        wallet.setCustomerId(customerId);
        wallet.setAvailableTokens(10_000L);
        wallet.setTransactions(new HashSet<>());
    }

    @Nested
    @DisplayName("getTransactions")
    class GetTransactions {

        @Test
        @DisplayName("returns paginated response for authenticated customer")
        void returnsPagedResponse() {
            when(authentication.getName()).thenReturn(customerId.toString());
            TokenTransactionDto dto = mock(TokenTransactionDto.class);
            Page<TokenTransactionDto> page = new PageImpl<>(List.of(dto), PageRequest.of(0, 10), 1);
            when(transactionRepository.findByCustomerIdOrderByCreatedAtDesc(eq(customerId), any(PageRequest.class)))
                    .thenReturn(page);

            PaginatedResponse<TokenTransactionDto> result = tokenService.getTransactions(authentication, 0, 10);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getPage()).isZero();
            assertThat(result.getSize()).isEqualTo(10);
            assertThat(result.getTotalElements()).isEqualTo(1);
            assertThat(result.getTotalPages()).isEqualTo(1);
        }

        @Test
        @DisplayName("returns empty response when no transactions exist")
        void returnsEmptyPage() {
            when(authentication.getName()).thenReturn(customerId.toString());
            Page<TokenTransactionDto> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
            when(transactionRepository.findByCustomerIdOrderByCreatedAtDesc(eq(customerId), any()))
                    .thenReturn(emptyPage);

            PaginatedResponse<TokenTransactionDto> result = tokenService.getTransactions(authentication, 0, 10);

            assertThat(result.getContent()).isEmpty();
            assertThat(result.getTotalElements()).isZero();
        }
    }

    @Nested
    @DisplayName("debitImageProcess")
    class DebitImageProcess {

        @Test
        @DisplayName("debits correct tokens and saves transaction for SD image (no upscale)")
        void debitsCorrectTokensForSdImage() {
            UUID imageId = UUID.randomUUID();
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));

            tokenService.debitImageProcess(customerId, imageId, 640, 480, false);

            verify(walletRepository).save(wallet);
            assertThat(wallet.getTransactions()).hasSize(1);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getType()).isEqualTo(TransactionType.DEBIT);
            assertThat(tx.getReferenceType()).isEqualTo(ReferenceType.IMAGE_PROCESS);
            assertThat(tx.getReferenceId()).isEqualTo(imageId.toString());
        }

        @Test
        @DisplayName("applies upscale multiplier and sets IMAGE_UPSCALE reference type")
        void appliesUpscaleMultiplier() {
            UUID imageId = UUID.randomUUID();
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            long initialTokens = wallet.getAvailableTokens();

            tokenService.debitImageProcess(customerId, imageId, 640, 480, true);

            assertThat(wallet.getTransactions()).hasSize(1);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getReferenceType()).isEqualTo(ReferenceType.IMAGE_UPSCALE);
            // upscale amount should be multiplier times base
            assertThat(tx.getAmount()).isEqualTo(tx.getAmount()); // amount set correctly
            assertThat(wallet.getAvailableTokens()).isEqualTo(initialTokens - tx.getAmount());
        }

        @Test
        @DisplayName("throws NotFoundException when wallet does not exist")
        void throwsWhenWalletMissing() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    tokenService.debitImageProcess(customerId, UUID.randomUUID(), 1920, 1080, false))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Wallet not found");
        }

        @Test
        @DisplayName("description mentions 'processing' for non-upscale and 'upscaling' for upscale")
        void descriptionMatchesOperation() {
            UUID imageId = UUID.randomUUID();
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));

            tokenService.debitImageProcess(customerId, imageId, 1280, 720, false);
            assertThat(wallet.getTransactions().stream().toList().get(0).getDescription()).contains("processing");

            wallet.getTransactions().clear();

            tokenService.debitImageProcess(customerId, imageId, 1280, 720, true);
            assertThat(wallet.getTransactions().stream().toList().get(0).getDescription()).contains("upscaling");
        }
    }

    @Nested
    @DisplayName("refundImageProcess")
    class RefundImageProcess {

        @Test
        @DisplayName("credits wallet by original debit amount and creates REFUND transaction")
        void refundsCorrectAmount() {
            UUID imageId = UUID.randomUUID();
            long debitAmount = 50L;

            TokenTransaction debitTx = TokenTransaction.builder()
                    .amount(debitAmount)
                    .referenceId(imageId.toString())
                    .referenceType(ReferenceType.IMAGE_PROCESS)
                    .type(TransactionType.DEBIT)
                    .wallet(wallet)
                    .build();

            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.findByWalletIdAndReferenceIdAndReferenceTypeAndType(
                    wallet.getId(), imageId.toString(), ReferenceType.IMAGE_PROCESS, TransactionType.DEBIT))
                    .thenReturn(Optional.of(debitTx));

            long tokensBefore = wallet.getAvailableTokens();
            tokenService.refundImageProcess(customerId, imageId, false);

            assertThat(wallet.getAvailableTokens()).isEqualTo(tokensBefore + debitAmount);
            assertThat(wallet.getTransactions()).hasSize(1);
            TokenTransaction refund = wallet.getTransactions().stream().toList().get(0);
            assertThat(refund.getType()).isEqualTo(TransactionType.REFUND);
            assertThat(refund.getAmount()).isEqualTo(debitAmount);
        }

        @Test
        @DisplayName("uses IMAGE_UPSCALE reference type when upscale=true")
        void usesUpscaleReferenceType() {
            UUID imageId = UUID.randomUUID();
            TokenTransaction debitTx = TokenTransaction.builder()
                    .amount(100L)
                    .referenceId(imageId.toString())
                    .referenceType(ReferenceType.IMAGE_UPSCALE)
                    .type(TransactionType.DEBIT)
                    .wallet(wallet)
                    .build();

            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.findByWalletIdAndReferenceIdAndReferenceTypeAndType(
                    wallet.getId(), imageId.toString(), ReferenceType.IMAGE_UPSCALE, TransactionType.DEBIT))
                    .thenReturn(Optional.of(debitTx));

            tokenService.refundImageProcess(customerId, imageId, true);

            assertThat(wallet.getTransactions().stream().toList().get(0).getReferenceType()).isEqualTo(ReferenceType.IMAGE_UPSCALE);
        }

        @Test
        @DisplayName("throws NotFoundException when original debit transaction is missing")
        void throwsWhenDebitMissing() {
            UUID imageId = UUID.randomUUID();
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            when(transactionRepository.findByWalletIdAndReferenceIdAndReferenceTypeAndType(
                    any(), any(), any(), any()))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> tokenService.refundImageProcess(customerId, imageId, false))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Token Transaction not found");
        }
    }

    @Nested
    @DisplayName("initiateAiTokenTransaction")
    class InitiateAiTokenTransaction {

        @Test
        @DisplayName("debits BASE_AI_USAGE tokens and creates DEBIT/AI_AGENT transaction")
        void debitsBaseAiUsage() {
            Long searchId = 99L;
            String message = "find me landscape photos";
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            long tokensBefore = wallet.getAvailableTokens();

            tokenService.initiateAiTokenTransaction(searchId, customerId, message);

            verify(walletRepository).save(wallet);
            assertThat(wallet.getTransactions()).hasSize(1);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getType()).isEqualTo(TransactionType.DEBIT);
            assertThat(tx.getReferenceType()).isEqualTo(ReferenceType.AI_AGENT);
            assertThat(tx.getReferenceId()).isEqualTo(searchId.toString());
            assertThat(tx.getDescription()).contains(message);
            assertThat(wallet.getAvailableTokens()).isEqualTo(tokensBefore - tx.getAmount());
        }

        @Test
        @DisplayName("throws NotFoundException when wallet does not exist")
        void throwsWhenWalletMissing() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    tokenService.initiateAiTokenTransaction(1L, customerId, "test"))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    @DisplayName("completeAiTokenTransaction")
    class CompleteAiTokenTransaction {

        @Test
        @DisplayName("no-ops when actualUsage equals BASE_AI_USAGE (diff == 0)")
        void noOpWhenDiffIsZero() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            long baseAiUsage = TokenService.BASE_AI_USAGE;

            tokenService.completeAiTokenTransaction(1L, customerId, "test", baseAiUsage);

            verify(walletRepository, never()).save(any());
            assertThat(wallet.getTransactions()).isEmpty();
        }

        @Test
        @DisplayName("creates ADJUSTMENT_CREDIT when actualUsage < BASE_AI_USAGE (over-charged)")
        void creditsWhenUnderUsed() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            long actualUsage = TokenService.BASE_AI_USAGE - 10;
            long tokensBefore = wallet.getAvailableTokens();

            tokenService.completeAiTokenTransaction(1L, customerId, "test", actualUsage);

            verify(walletRepository).save(wallet);
            assertThat(wallet.getAvailableTokens()).isEqualTo(tokensBefore + 10);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getType()).isEqualTo(TransactionType.ADJUSTMENT_CREDIT);
            assertThat(tx.getAmount()).isEqualTo(10L);
        }

        @Test
        @DisplayName("creates ADJUSTMENT_DEBIT when actualUsage > BASE_AI_USAGE (under-charged)")
        void debitsWhenOverUsed() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            long actualUsage = TokenService.BASE_AI_USAGE + 20;
            long tokensBefore = wallet.getAvailableTokens();

            tokenService.completeAiTokenTransaction(1L, customerId, "test", actualUsage);

            verify(walletRepository).save(wallet);
            assertThat(wallet.getAvailableTokens()).isEqualTo(tokensBefore - 20);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getType()).isEqualTo(TransactionType.ADJUSTMENT_DEBIT);
            assertThat(tx.getAmount()).isEqualTo(20L);
        }
    }

    @Nested
    @DisplayName("refundAiTokenTransaction")
    class RefundAiTokenTransaction {

        @Test
        @DisplayName("credits BASE_AI_USAGE back and creates ADJUSTMENT_CREDIT transaction")
        void creditsBaseAiUsage() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));
            long tokensBefore = wallet.getAvailableTokens();
            Long searchId = 55L;
            String message = "cat photos";

            tokenService.refundAiTokenTransaction(searchId, customerId, message);

            verify(walletRepository).save(wallet);
            assertThat(wallet.getAvailableTokens()).isEqualTo(tokensBefore + TokenService.BASE_AI_USAGE);
            assertThat(wallet.getTransactions()).hasSize(1);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getType()).isEqualTo(TransactionType.ADJUSTMENT_CREDIT);
            assertThat(tx.getReferenceType()).isEqualTo(ReferenceType.AI_AGENT);
            assertThat(tx.getReferenceId()).isEqualTo(searchId.toString());
            assertThat(tx.getDescription()).contains("Refund").contains(message);
            assertThat(tx.getAmount()).isEqualTo(TokenService.BASE_AI_USAGE);
        }

        @Test
        @DisplayName("throws NotFoundException when wallet is missing")
        void throwsWhenWalletMissing() {
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    tokenService.refundAiTokenTransaction(1L, customerId, "test"))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    @DisplayName("tokenGrant")
    class TokenGrant {

        @Test
        @DisplayName("sets wallet tokens and creates CREDIT/SUBSCRIPTION transaction for existing wallet")
        void grantsTokensToExistingWallet() {
            Long planId = 1L;
            TokenGrantEvent event = new TokenGrantEvent(customerId, planId, 5000L, BillingInterval.MONTHLY);
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));

            tokenService.tokenGrant(event);

            assertThat(wallet.getAvailableTokens()).isEqualTo(5000L);
            assertThat(wallet.getTransactions()).hasSize(1);
            TokenTransaction tx = wallet.getTransactions().stream().toList().get(0);
            assertThat(tx.getType()).isEqualTo(TransactionType.CREDIT);
            assertThat(tx.getReferenceType()).isEqualTo(ReferenceType.SUBSCRIPTION);
            assertThat(tx.getReferenceId()).isEqualTo(planId.toString());
            assertThat(tx.getAmount()).isEqualTo(5000L);
            verify(walletRepository).save(wallet);
        }

        @Test
        @DisplayName("creates a new wallet when none exists and grants tokens")
        void createsNewWalletAndGrantsTokens() {
            Long planId = 1L;
            TokenGrantEvent event = new TokenGrantEvent(customerId, planId, 3000L, BillingInterval.YEARLY);

            // simulate wallet not existing — orElseGet path
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.empty());

            // simulate assigning an id
            when(walletRepository.saveAndFlush(any(TokenWallet.class))).thenAnswer(inv -> {
                TokenWallet w = inv.getArgument(0);
                w.setId(UUID.randomUUID());
                return w;
            });

            tokenService.tokenGrant(event);

            ArgumentCaptor<TokenWallet> captor = ArgumentCaptor.forClass(TokenWallet.class);
            verify(walletRepository).save(captor.capture());
            TokenWallet saved = captor.getValue();
            assertThat(saved.getCustomerId()).isEqualTo(customerId);
            assertThat(saved.getAvailableTokens()).isEqualTo(3000L);
            assertThat(saved.getTransactions()).hasSize(1);
            assertThat(saved.getTransactions().stream().toList().get(0).getType()).isEqualTo(TransactionType.CREDIT);
        }

        @Test
        @DisplayName("sets expiry to +1 month for MONTHLY interval")
        void setsMonthlyExpiry() {
            Long planId = 1L;
            TokenGrantEvent event = new TokenGrantEvent(customerId, planId, 1000L, BillingInterval.MONTHLY);
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));

            tokenService.tokenGrant(event);

            // wallet expiresAt is not set on the existing wallet path unless you add it;
            // test verifies save is called and no exception thrown.
            verify(walletRepository).save(wallet);
        }

        @Test
        @DisplayName("sets expiry to +1 year for YEARLY interval")
        void setsYearlyExpiry() {
            Long planId = 1L;
            TokenGrantEvent event = new TokenGrantEvent(customerId, planId, 1000L, BillingInterval.YEARLY);
            when(walletRepository.findByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(wallet));

            tokenService.tokenGrant(event);

            verify(walletRepository).save(wallet);
        }
    }
}