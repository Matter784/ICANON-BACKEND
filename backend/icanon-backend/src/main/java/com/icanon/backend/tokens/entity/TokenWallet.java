package com.icanon.backend.tokens.entity;

import com.icanon.backend.common.custom_exception.InsufficientTokensException;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "token_wallet")
public class TokenWallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID customerId;

    @Builder.Default
    @OneToMany(
            mappedBy = "wallet",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL
    )
    private Set<TokenTransaction> transactions = new HashSet<>();

    @Column(nullable = false)
    private long availableTokens = 0L;

    private Instant expiresAt;

    private Instant updatedAt;

    @Version
    private int version;

    @PrePersist
    @PreUpdate
    public void pre() {
        updatedAt = Instant.now();
    }

    public void debit(long amount) {
        if (this.availableTokens < amount) {
            throw new InsufficientTokensException("Insufficient tokens");
        }
        this.availableTokens -= amount;
    }

    public void credit(long amount) {
        this.availableTokens += amount;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        TokenWallet that = (TokenWallet) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
