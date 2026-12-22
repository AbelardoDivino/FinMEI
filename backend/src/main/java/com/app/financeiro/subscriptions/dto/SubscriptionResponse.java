package com.app.financeiro.subscriptions.dto;

import com.app.financeiro.subscriptions.model.Subscription;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;

import java.math.RoundingMode;

public record SubscriptionResponse(
    String id,
    String planCode,
    SubscriptionStatus status,
    String provider,
    String providerSubscriptionId,
    String amount,
    String currentPeriodStart,
    String currentPeriodEnd,
    int teamAccountLimit
) {
    public static SubscriptionResponse from(Subscription sub, int teamLimit) {
        return new SubscriptionResponse(
            sub.getId(), sub.getPlanCode(), sub.getStatus(), sub.getProvider(),
            sub.getProviderSubscriptionId(),
            sub.getAmount() == null ? null : sub.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
            sub.getCurrentPeriodStart() == null ? null : sub.getCurrentPeriodStart().toString(),
            sub.getCurrentPeriodEnd() == null ? null : sub.getCurrentPeriodEnd().toString(),
            teamLimit
        );
    }

    public static SubscriptionResponse none() {
        return new SubscriptionResponse(null, null, SubscriptionStatus.NONE, null, null, null, null, null, 0);
    }
}
