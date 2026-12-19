package com.app.financeiro.payments.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentProviderFactory {

    private final MercadoPagoProvider mercadoPagoProvider;
    private final SandboxProvider sandboxProvider;
    private final String configured;

    public PaymentProviderFactory(
        MercadoPagoProvider mercadoPagoProvider,
        SandboxProvider sandboxProvider,
        @Value("${app.payments.provider:SANDBOX}") String configured
    ) {
        this.mercadoPagoProvider = mercadoPagoProvider;
        this.sandboxProvider = sandboxProvider;
        this.configured = configured;
    }

    public PaymentProvider current() {
        return "MERCADO_PAGO".equalsIgnoreCase(configured) ? mercadoPagoProvider : sandboxProvider;
    }
}
