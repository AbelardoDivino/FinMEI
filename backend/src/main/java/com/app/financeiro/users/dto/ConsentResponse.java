package com.app.financeiro.users.dto;

import com.app.financeiro.users.model.Consent;

public record ConsentResponse(
    String key,
    boolean enabled,
    String version,
    String purpose,
    String updatedAt
) {
    public static ConsentResponse from(Consent consent) {
        return new ConsentResponse(
            consent.getKey(), consent.isEnabled(), consent.getVersion(), consent.getPurpose(),
            consent.getUpdatedAt() == null ? null : consent.getUpdatedAt().toString());
    }
}
