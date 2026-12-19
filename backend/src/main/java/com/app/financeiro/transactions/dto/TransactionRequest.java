package com.app.financeiro.transactions.dto;

import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Categoria é resolvida no backend a partir de categoryId; cliente não define categoryName. */
public record TransactionRequest(
    @NotNull TransactionType type,
    @NotBlank String description,
    @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 2) BigDecimal amount,
    @NotNull String categoryId,
    @NotNull TransactionStatus status,
    @NotNull LocalDate transactionDate,
    String clientId,
    String notes
) {
}
