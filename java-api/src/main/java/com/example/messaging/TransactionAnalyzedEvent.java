package com.example.messaging;

public record TransactionAnalyzedEvent(
    Long transactionId,
    Integer riskScore,
    String riskLevel
) {}