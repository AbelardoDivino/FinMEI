package com.app.financeiro.auth.dto;

import com.app.financeiro.users.dto.UserResponse;

/** Tokens são enviados em cookies HttpOnly; o corpo não contém segredos. */
public record AuthResponse(UserResponse user, long expiresInSeconds) {
}
