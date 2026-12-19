package com.app.financeiro.payments.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Evento de webhook registrado para idempotência (sem payload sensível). */
@Document(collection = "webhook_events")
public class WebhookEvent {

    @Id
    private String id;

    private String provider;
    private String topic;
    private String resourceId;
    private String outcome;
    private Instant processedAt = Instant.now();

    public WebhookEvent() {
    }

    public WebhookEvent(String id, String provider, String topic, String resourceId, String outcome) {
        this.id = id;
        this.provider = provider;
        this.topic = topic;
        this.resourceId = resourceId;
        this.outcome = outcome;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }
    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant processedAt) { this.processedAt = processedAt; }
}
