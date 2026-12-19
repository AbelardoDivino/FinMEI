package com.app.financeiro.clients.dto;

import com.app.financeiro.clients.model.Client;

public record ClientResponse(
    String id,
    String name,
    String document,
    String email,
    String phone,
    String createdAt
) {
    public static ClientResponse from(Client client) {
        return new ClientResponse(
            client.getId(), client.getName(), client.getDocument(), client.getEmail(),
            client.getPhone(), client.getCreatedAt() == null ? null : client.getCreatedAt().toString());
    }
}
