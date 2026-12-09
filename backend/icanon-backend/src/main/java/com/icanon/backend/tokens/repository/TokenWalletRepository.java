package com.icanon.backend.tokens.repository;

import com.icanon.backend.tokens.entity.TokenWallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface TokenWalletRepository extends JpaRepository<TokenWallet, UUID> {
    Optional<TokenWallet> findByCustomerId(UUID customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                select w from TokenWallet w
                where w.customerId = :customerId
            """)
    Optional<TokenWallet> findByCustomerIdForUpdate(UUID customerId);
}
