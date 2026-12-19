package com.app.financeiro.subscriptions.service;

import com.app.financeiro.payments.provider.PaymentProvider;
import com.app.financeiro.payments.provider.PaymentProviderFactory;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.dto.SubscriptionResponse;
import com.app.financeiro.subscriptions.model.Plan;
import com.app.financeiro.subscriptions.model.Subscription;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;
import com.app.financeiro.subscriptions.repository.SubscriptionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Direitos Premium são decididos no backend; retorno do navegador nunca ativa a assinatura. */
@Service
public class SubscriptionService {

    private final SubscriptionRepository repository;
    private final PlanService planService;
    private final PaymentProviderFactory providerFactory;
    private final AuditService auditService;

    public SubscriptionService(
        SubscriptionRepository repository,
        PlanService planService,
        PaymentProviderFactory providerFactory,
        AuditService auditService
    ) {
        this.repository = repository;
        this.planService = planService;
        this.providerFactory = providerFactory;
        this.auditService = auditService;
    }

    public SubscriptionResponse current(String workspaceId) {
        return repository.findFirstByWorkspaceIdOrderByCreatedAtDesc(workspaceId)
            .map(sub -> SubscriptionResponse.from(sub,
                planService.teamAccountLimit(sub.getPlanCode())))
            .orElseGet(SubscriptionResponse::none);
    }

    public Checkout checkout(String userId, String workspaceId, String email, String planCode,
                             String notificationUrl) {
        Plan plan = planService.findActive(planCode);
        PaymentProvider provider = providerFactory.current();
        PaymentProvider.Checkout result = provider.createCheckout(
            plan.getCode(), workspaceId, email,
            new PaymentProvider.BigDecimalAmount(plan.getAmount().toPlainString()), notificationUrl);

        Subscription sub = new Subscription(workspaceId, userId, plan.getCode(),
            provider.name(), plan.getAmount());
        sub.setProviderSubscriptionId(result.providerSubscriptionId());
        repository.save(sub);
        auditService.log(workspaceId, "CHECKOUT_STARTED");
        return new Checkout(provider.name(), result.providerSubscriptionId(), result.checkoutUrl(),
            SubscriptionStatus.PENDING);
    }

    /** Aplica status confirmado pelo provedor. Eventos fora de ordem não regressam ACCESS. */
    public void applyProviderStatus(String providerSubscriptionId,
                                    PaymentProvider.ProviderStatus status) {
        Subscription sub = repository.findByProviderSubscriptionId(providerSubscriptionId)
            .orElse(null);
        if (sub == null) return;
        if (sub.getStatus() == SubscriptionStatus.ACTIVE
            && status.status() == SubscriptionStatus.PENDING) {
            return; // evento antigo/pendente não revoga acesso já ativo
        }
        sub.setStatus(status.status());
        if (status.periodStart() != null) sub.setCurrentPeriodStart(status.periodStart());
        if (status.periodEnd() != null) sub.setCurrentPeriodEnd(status.periodEnd());
        sub.setUpdatedAt(java.time.Instant.now());
        repository.save(sub);
        auditService.log(sub.getWorkspaceId(), "SUBSCRIPTION_STATUS_" + status.status());
    }

    public SubscriptionResponse cancel(String workspaceId) {
        Subscription sub = repository.findFirstByWorkspaceIdOrderByCreatedAtDesc(workspaceId)
            .orElseThrow(() -> new DomainException("SUBSCRIPTION_NOT_FOUND", "Assinatura não encontrada"));
        sub.setStatus(SubscriptionStatus.CANCELLED);
        sub.setUpdatedAt(java.time.Instant.now());
        repository.save(sub);
        auditService.log(workspaceId, "SUBSCRIPTION_CANCELLED");
        return SubscriptionResponse.from(sub,
            planService.teamAccountLimit(sub.getPlanCode()));
    }

    /** Plano ativo para fins de direitos; NONE se não houver assinatura ativa. */
    public String activePlanCode(String workspaceId) {
        return repository.findFirstByWorkspaceIdOrderByCreatedAtDesc(workspaceId)
            .filter(sub -> sub.getStatus().grantsAccess())
            .map(Subscription::getPlanCode)
            .orElse(null);
    }

    public record Checkout(String provider, String providerSubscriptionId,
                           String checkoutUrl, SubscriptionStatus status) {
    }
}
