package com.app.financeiro.users.dto;

import com.app.financeiro.users.model.TaxRegime;
import jakarta.validation.constraints.NotBlank;

public record UpdateUserRequest(
    @NotBlank String name,
    TaxRegime taxRegime
) {
}
