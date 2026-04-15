package com.example.domain;

public enum TransactionStatus {
    PENDING,
    APPROVED,
    REVIEW,
    BLOCKED;

    public static TransactionStatus fromRiskLevel(String riskLevel) {
        return switch (riskLevel) {
            case "LOW" -> APPROVED;
            case "MEDIUM" -> REVIEW;
            case "HIGH" -> BLOCKED;
            default -> throw new IllegalArgumentException("Invalid risk level");
        };
    }
}