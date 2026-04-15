package com.example.messaging;

public record TransactionCreatedEvent(
        Long id,
        Double amount,
        String currency
) {}