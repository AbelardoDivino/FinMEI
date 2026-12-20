package com.app.financeiro.users.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Consentimento registrado com versão do texto, finalidade e ação afirmativa do titular. */
@Document(collection = "consents")
public class Consent {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String key;
    private boolean enabled;
    private String version;
    private String purpose;
    private Instant updatedAt = Instant.now();

    public Consent() {
    }

    public Consent(String userId, String key, boolean enabled, String version, String purpose) {
        this.userId = userId;
        this.key = key;
        this.enabled = enabled;
        this.version = version;
        this.purpose = purpose;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
