package com.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TransactionRequestDTO(
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be greater then 0")
    Double amount,

    @NotBlank(message = "currency is required")
    String currency
) {}