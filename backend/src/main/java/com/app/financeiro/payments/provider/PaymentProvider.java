package com.app.financeiro.payments.provider;

import com.app.financeiro.subscriptions.model.SubscriptionStatus;

/** Abstração para Mercado Pago, Apple, Google e sandbox de desenvolvimento. */
public interface PaymentProvider {

    String name();

    Checkout createCheckout(String planCode, String workspaceId, String email,
                            BigDecimalAmount amount, String notificationUrl);

    ProviderStatus confirm(String providerSubscriptionId);

    record Checkout(String providerSubscriptionId, String checkoutUrl) {
    }

    record ProviderStatus(SubscriptionStatus status, java.time.LocalDate periodStart,
                          java.time.LocalDate periodEnd) {
    }

    /** Valor com precisão decimal (evita double em pagamento). */
    record BigDecimalAmount(String value) {
    }
}
