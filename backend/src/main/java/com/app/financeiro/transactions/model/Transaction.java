package com.app.financeiro.transactions.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** BigDecimal é persistido pelo Spring Data MongoDB como Decimal128 (precisão exata). */
@Document(collection = "transactions")
public class Transaction {

    @Id
    private String id;

    @Indexed
    private String userId;

    private TransactionType type;
    private String description;
    private BigDecimal amount;
    private String currency = "BRL";
    private String categoryId;
    private String categoryName;
    private TransactionStatus status;
    private LocalDate transactionDate;

    @Indexed
    private String clientId;

    /** Vínculo com recebível de origem; impede duplicidade de receita. */
    private String linkedReceivableId;
    private String notes;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public Transaction() {
    }

    public Transaction(String userId, TransactionType type, String description, BigDecimal amount,
                       String categoryId, String categoryName, TransactionStatus status,
                       LocalDate transactionDate, String clientId, String notes) {
        this.userId = userId;
        this.type = type;
        this.description = description;
        this.amount = amount;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.status = status;
        this.transactionDate = transactionDate;
        this.clientId = clientId;
        this.notes = notes;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
    public LocalDate getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDate transactionDate) { this.transactionDate = transactionDate; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getLinkedReceivableId() { return linkedReceivableId; }
    public void setLinkedReceivableId(String linkedReceivableId) { this.linkedReceivableId = linkedReceivableId; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
