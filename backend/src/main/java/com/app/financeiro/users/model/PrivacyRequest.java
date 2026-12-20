package com.app.financeiro.users.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "privacy_requests")
public class PrivacyRequest {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String type;
    private String status = "OPEN";
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public PrivacyRequest() {
    }

    public PrivacyRequest(String userId, String type) {
        this.userId = userId;
        this.type = type;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
