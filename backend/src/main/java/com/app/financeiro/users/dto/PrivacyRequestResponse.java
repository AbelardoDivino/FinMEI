package com.app.financeiro.users.dto;

import com.app.financeiro.users.model.PrivacyRequest;

public record PrivacyRequestResponse(
    String id,
    String type,
    String status,
    String createdAt
) {
    public static PrivacyRequestResponse from(PrivacyRequest request) {
        return new PrivacyRequestResponse(
            request.getId(), request.getType(), request.getStatus(),
            request.getCreatedAt() == null ? null : request.getCreatedAt().toString());
    }
}
