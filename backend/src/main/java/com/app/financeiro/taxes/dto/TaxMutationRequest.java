package com.app.financeiro.taxes.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TaxMutationRequest(
    @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}") String competence,
    @NotNull @DecimalMin("0.00") BigDecimal amount,
    LocalDate paidDate,
    String note
) {
}
