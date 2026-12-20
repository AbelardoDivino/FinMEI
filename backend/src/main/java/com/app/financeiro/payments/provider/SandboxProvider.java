package com.app.financeiro.payments.provider;

import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Provedor de DESENVOLVIMENTO: nunca aprova pagamento sozinho e é desabilitado em produção. */
@Component
public class SandboxProvider implements PaymentProvider {

    private final boolean enabled;
    private final String webBase;
    private final Set<String> approved = ConcurrentHashMap.newKeySet();

    public SandboxProvider(
        @Value("${app.payments.sandbox:false}") boolean enabled,
        @Value("${app.web-base-url:http://localhost:3000}") String webBase
    ) {
        this.enabled = enabled;
        this.webBase = webBase;
    }

    @Override
    public String name() {
        return "SANDBOX";
    }

    @Override
    public Checkout createCheckout(String planCode, String workspaceId, String email,
                                   BigDecimalAmount amount, String notificationUrl) {
        if (!enabled) {
            throw new DomainException("PAYMENT_PROVIDER_UNAVAILABLE", "Sandbox de pagamento desabilitado");
        }
        String id = "sandbox-" + UUID.randomUUID();
        return new Checkout(id, webBase + "/plans?sandbox=" + id);
    }

    /** Marcado apenas pelo endpoint de simulação de webhook assinado em desenvolvimento. */
    public void approve(String providerSubscriptionId) {
        if (!enabled) return;
        approved.add(providerSubscriptionId);
    }

    @Override
    public ProviderStatus confirm(String providerSubscriptionId) {
        if (approved.contains(providerSubscriptionId)) {
            LocalDate now = LocalDate.now(java.time.ZoneOffset.UTC);
            return new ProviderStatus(SubscriptionStatus.ACTIVE, now, now.plusMonths(1));
        }
        // Nunca aprova automaticamente: apenas um webhook assinado pode mudar o status.
        return new ProviderStatus(SubscriptionStatus.PENDING, null, null);
    }
}
