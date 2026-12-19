package com.app.financeiro.categories.dto;

import com.app.financeiro.transactions.model.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CategoryRequest(
    @NotBlank String name,
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Cor deve ser hexadecimal (#RRGGBB)") String color,
    @NotNull TransactionType kind
) {
}
