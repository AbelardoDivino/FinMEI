package com.app.financeiro.payments.service;

import com.app.financeiro.payments.provider.PaymentProvider;
import com.app.financeiro.payments.provider.PaymentProviderFactory;
import com.app.financeiro.payments.provider.SandboxProvider;
import com.app.financeiro.payments.repository.WebhookEventRepository;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

    @Mock private WebhookEventRepository eventRepository;
    @Mock private PaymentProviderFactory providerFactory;
    @Mock private SandboxProvider sandboxProvider;
    @Mock private PaymentProvider provider;
    @Mock private SubscriptionService subscriptionService;

    private WebhookService service;

    @BeforeEach
    void setUp() {
        service = new WebhookService(eventRepository, providerFactory, sandboxProvider, subscriptionService);
    }

    private Map<String, Object> body() {
        return Map.of("type", "subscription_preapproval",
            "data", Map.of("id", "sub-123"), "action", "subscription.authorized");
    }

    @Test
    void assinaturaInvalidaERejeitada() {
        assertThrows(DomainException.class,
            () -> service.process("MERCADO_PAGO", "req-1", "bad", false, body()));
        verifyNoInteractions(subscriptionService, eventRepository);
    }

    @Test
    void eventoDuplicadoNaoAplicaEfeito() {
        when(eventRepository.existsById("req-1:subscription_preapproval:sub-123")).thenReturn(true);

        WebhookService.Result result = service.process("MERCADO_PAGO", "req-1", "sig", true, body());

        assertTrue(result.duplicate());
        assertEquals("DUPLICATE", result.result());
        verifyNoInteractions(subscriptionService, providerFactory);
        verify(eventRepository, never()).save(any());
    }

    @Test
    void webhookAssinadoConsultaProvedorEAtualizaStatus() {
        when(eventRepository.existsById(anyString())).thenReturn(false);
        when(providerFactory.current()).thenReturn(provider);
        when(provider.confirm("sub-123")).thenReturn(new PaymentProvider.ProviderStatus(
            SubscriptionStatus.ACTIVE, LocalDate.of(2026, 12, 19), LocalDate.of(2027, 1, 19)));

        WebhookService.Result result = service.process("MERCADO_PAGO", "req-2", "sig", true, body());

        assertEquals("PROCESSED", result.result());
        assertEquals("ACTIVE", result.outcome());
        verify(subscriptionService).applyProviderStatus(eq("sub-123"), any());
        verify(eventRepository).save(any());
    }

    @Test
    void webhookSandboxUsaProvedorSandbox() {
        when(eventRepository.existsById(anyString())).thenReturn(false);
        when(sandboxProvider.confirm("sub-123")).thenReturn(new PaymentProvider.ProviderStatus(
            SubscriptionStatus.ACTIVE, LocalDate.of(2026, 12, 21), LocalDate.of(2027, 1, 21)));

        WebhookService.Result result = service.process("SANDBOX", "sim-1", "sig", true, body());

        assertEquals("ACTIVE", result.outcome());
        verify(sandboxProvider).confirm("sub-123");
        verifyNoInteractions(providerFactory);
    }

    @Test
    void topicDePagamentoNaoAlteraAcesso() {
        when(eventRepository.existsById(anyString())).thenReturn(false);
        Map<String, Object> paymentBody = Map.of("type", "payment", "data", Map.of("id", "pay-1"));

        WebhookService.Result result = service.process("MERCADO_PAGO", "req-3", "sig", true, paymentBody);

        assertEquals("IGNORED", result.outcome());
        verifyNoInteractions(subscriptionService, providerFactory);
    }
}
