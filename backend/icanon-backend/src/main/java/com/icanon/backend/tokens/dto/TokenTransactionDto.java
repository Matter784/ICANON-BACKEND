package com.icanon.backend.tokens.dto;

import java.time.Instant;

import com.icanon.backend.tokens.entity.ReferenceType;
import com.icanon.backend.tokens.entity.TransactionType;

public record TokenTransactionDto(
    TransactionType transactionType,
    ReferenceType referenceType,
    String referenceId,
    long amount,
    long balanceAfter,
    String description,
    Instant createdAt
){}
