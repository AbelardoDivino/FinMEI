package com.app.financeiro.transactions.dto;

import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;

import java.math.RoundingMode;
import java.time.LocalDate;

/** Valor monetário serializado como string decimal — nunca float/double. */
public record TransactionResponse(
    String id,
    TransactionType type,
    String description,
    String amount,
    String currency,
    String categoryId,
    String categoryName,
    TransactionStatus status,
    LocalDate transactionDate,
    String clientId,
    String linkedReceivableId,
    String notes,
    String createdAt,
    String updatedAt
) {
    public static TransactionResponse from(Transaction tx) {
        String decimal = tx.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString();
        return new TransactionResponse(
            tx.getId(), tx.getType(), tx.getDescription(), decimal, tx.getCurrency(),
            tx.getCategoryId(), tx.getCategoryName(), tx.getStatus(), tx.getTransactionDate(),
            tx.getClientId(), tx.getLinkedReceivableId(), tx.getNotes(),
            tx.getCreatedAt() == null ? null : tx.getCreatedAt().toString(),
            tx.getUpdatedAt() == null ? null : tx.getUpdatedAt().toString()
        );
    }
}
