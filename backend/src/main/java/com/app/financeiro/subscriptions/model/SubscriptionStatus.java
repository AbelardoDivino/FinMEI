package com.app.financeiro.subscriptions.model;

public enum SubscriptionStatus {
    NONE,
    PENDING,
    ACTIVE,
    PAST_DUE,
    PAUSED,
    CANCELLED,
    EXPIRED,
    REFUNDED;

    public boolean grantsAccess() {
        return this == ACTIVE;
    }
}
