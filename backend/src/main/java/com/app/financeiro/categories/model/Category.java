package com.app.financeiro.categories.model;

import com.app.financeiro.transactions.model.TransactionType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "categories")
public class Category {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String name;
    private String color;
    private TransactionType kind;

    public Category() {
    }

    public Category(String userId, String name, String color, TransactionType kind) {
        this.userId = userId;
        this.name = name;
        this.color = color;
        this.kind = kind;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public TransactionType getKind() { return kind; }
    public void setKind(TransactionType kind) { this.kind = kind; }
}
