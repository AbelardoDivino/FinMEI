package com.app.financeiro.auth.dto;

import com.app.financeiro.users.dto.UserResponse;

/** Autenticação para apps nativos: tokens no corpo da resposta, sem cookies. */
public record MobileAuthResponse(
    UserResponse user,
    String accessToken,
    String refreshToken,
    long expiresInSeconds
) {
}
