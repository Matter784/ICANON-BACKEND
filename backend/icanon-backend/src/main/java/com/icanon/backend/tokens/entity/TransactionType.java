package com.icanon.backend.tokens.entity;

public enum TransactionType {
    CREDIT,
    DEBIT,
    EXPIRED,
    REFUND,
    ADJUSTMENT_CREDIT,
    ADJUSTMENT_DEBIT,
    ;

    public static TransactionType fromString(String type) {
        for (TransactionType transactionType : TransactionType.values()) {
            if (transactionType.name().equalsIgnoreCase(type)) {
                return transactionType;
            }
        }
        throw new IllegalArgumentException("Invalid reference type: " + type);
    }
}
