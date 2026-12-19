package com.app.financeiro.clients.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ClientRequest(
    @NotBlank String name,
    String document,
    @Email String email,
    String phone
) {
}
