package com.icanon.backend.tokens.repository;

import com.icanon.backend.tokens.dto.TokenTransactionDto;
import com.icanon.backend.tokens.entity.ReferenceType;
import com.icanon.backend.tokens.entity.TokenTransaction;
import com.icanon.backend.tokens.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface TokenTransactionRepository extends JpaRepository<TokenTransaction, Long> {
    @Query("""
                    SELECT new com.icanon.backend.tokens.dto.TokenTransactionDto(
                        tt.type,
                        tt.referenceType,
                        tt.referenceId,
                        tt.amount,
                        tt.balanceAfter,
                        tt.description,
                        tt.createdAt
                    )
                    FROM TokenTransaction tt
                    WHERE tt.wallet.customerId = :customerId
                    ORDER BY createdAt DESC
            """)
    Page<TokenTransactionDto> findByCustomerIdOrderByCreatedAtDesc(UUID customerId, Pageable pageable);

    Optional<TokenTransaction> findByWalletIdAndReferenceIdAndReferenceTypeAndType(
            UUID walletId, String referenceId, ReferenceType referenceType, TransactionType transactionType
    );
}
