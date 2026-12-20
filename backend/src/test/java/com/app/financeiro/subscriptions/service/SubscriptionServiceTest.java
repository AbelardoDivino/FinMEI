package com.app.financeiro.subscriptions.service;

import com.app.financeiro.payments.provider.PaymentProvider;
import com.app.financeiro.payments.provider.PaymentProviderFactory;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.subscriptions.model.Plan;
import com.app.financeiro.subscriptions.model.Subscription;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;
import com.app.financeiro.subscriptions.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock private SubscriptionRepository repository;
    @Mock private PlanService planService;
    @Mock private PaymentProviderFactory providerFactory;
    @Mock private PaymentProvider provider;
    @Mock private AuditService auditService;

    private SubscriptionService service;

    @BeforeEach
    void setUp() {
        service = new SubscriptionService(repository, planService, providerFactory, auditService);
    }

    @Test
    void checkoutUsaPrecoDoBackendENaoAprovaPagamento() {
        when(planService.findActive("PREMIUM_MONTHLY")).thenReturn(new Plan(
            "PREMIUM_MONTHLY", "Premium", new BigDecimal("29.90"), "MONTHLY", java.util.List.of(), 1));
        when(providerFactory.current()).thenReturn(provider);
        when(provider.name()).thenReturn("SANDBOX");
        when(provider.createCheckout(anyString(), anyString(), anyString(), any(), anyString()))
            .thenReturn(new PaymentProvider.Checkout("sandbox-1", "http://localhost:3000/plans?sandbox=sandbox-1"));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SubscriptionService.Checkout result = service.checkout(
            "u1", "ws", "u1@teste.com", "PREMIUM_MONTHLY", "http://localhost:8081/webhook");

        assertEquals("sandbox-1", result.providerSubscriptionId());
        assertEquals(SubscriptionStatus.PENDING, result.status());
        ArgumentCaptor<PaymentProvider.BigDecimalAmount> amount =
            ArgumentCaptor.forClass(PaymentProvider.BigDecimalAmount.class);
        verify(provider).createCheckout(eq("PREMIUM_MONTHLY"), eq("ws"), eq("u1@teste.com"),
            amount.capture(), anyString());
        assertEquals("29.90", amount.getValue().value());
    }

    @Test
    void assinaturaPendenteNaoConcedeDireitos() {
        Subscription sub = new Subscription("ws", "u1", "PREMIUM_PLUS_MONTHLY", "SANDBOX", BigDecimal.TEN);
        sub.setStatus(SubscriptionStatus.PENDING);
        when(repository.findFirstByWorkspaceIdOrderByCreatedAtDesc("ws")).thenReturn(Optional.of(sub));

        assertNull(service.activePlanCode("ws"));
    }

    @Test
    void statusAtivoConcedeDireitosECancelamentoRevoga() {
        Subscription sub = new Subscription("ws", "u1", "PREMIUM_PLUS_MONTHLY", "SANDBOX", BigDecimal.TEN);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        when(repository.findFirstByWorkspaceIdOrderByCreatedAtDesc("ws")).thenReturn(Optional.of(sub));
        when(planService.teamAccountLimit("PREMIUM_PLUS_MONTHLY")).thenReturn(10);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("PREMIUM_PLUS_MONTHLY", service.activePlanCode("ws"));
        service.cancel("ws");
        assertEquals(SubscriptionStatus.CANCELLED, sub.getStatus());
        verify(auditService).log("ws", "SUBSCRIPTION_CANCELLED");
    }

    @Test
    void eventoPendenteNaoRegrideAssinaturaAtiva() {
        Subscription sub = new Subscription("ws", "u1", "PREMIUM_MONTHLY", "SANDBOX", BigDecimal.TEN);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        when(repository.findByProviderSubscriptionId("sub-1")).thenReturn(Optional.of(sub));

        service.applyProviderStatus("sub-1", new PaymentProvider.ProviderStatus(
            SubscriptionStatus.PENDING, null, null));

        assertEquals(SubscriptionStatus.ACTIVE, sub.getStatus());
        verify(repository, never()).save(any());
    }
}
