package com.app.financeiro.receivables.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "receivables")
public class Receivable {

    @Id
    private String id;

    @Indexed
    private String workspaceId;

    private String clientId;
    private String clientName;
    private String description;
    private BigDecimal amount;
    private LocalDate dueDate;
    private ReceivableStatus status = ReceivableStatus.PENDING;

    /** Vínculo com a movimentação criada ao marcar como recebido (anti-duplicidade). */
    private String linkedTransactionId;

    private String updatedBy;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public Receivable() {
    }

    public Receivable(String workspaceId, String clientId, String clientName, String description,
                      BigDecimal amount, LocalDate dueDate) {
        this.workspaceId = workspaceId;
        this.clientId = clientId;
        this.clientName = clientName;
        this.description = description;
        this.amount = amount;
        this.dueDate = dueDate;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(String workspaceId) { this.workspaceId = workspaceId; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public ReceivableStatus getStatus() { return status; }
    public void setStatus(ReceivableStatus status) { this.status = status; }
    public String getLinkedTransactionId() { return linkedTransactionId; }
    public void setLinkedTransactionId(String linkedTransactionId) { this.linkedTransactionId = linkedTransactionId; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
