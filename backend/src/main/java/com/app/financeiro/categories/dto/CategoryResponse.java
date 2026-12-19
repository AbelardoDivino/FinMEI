package com.app.financeiro.categories.dto;

import com.app.financeiro.categories.model.Category;
import com.app.financeiro.transactions.model.TransactionType;

public record CategoryResponse(
    String id,
    String name,
    String color,
    TransactionType kind
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getColor(), category.getKind());
    }
}
