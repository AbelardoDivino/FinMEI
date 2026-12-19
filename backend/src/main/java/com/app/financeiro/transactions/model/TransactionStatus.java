package com.app.financeiro.transactions.model;

public enum TransactionStatus {
    RECEIVED,
    PENDING,
    PAID,
    TO_RECEIVE;

    /** Somente valores recebidos/pagos entram nos indicadores. */
    public boolean isCounted() {
        return this == RECEIVED || this == PAID;
    }
}
