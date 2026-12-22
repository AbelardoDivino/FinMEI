package com.app.financeiro.payments.service;

import com.app.financeiro.payments.model.WebhookEvent;
import com.app.financeiro.payments.provider.PaymentProvider;
import com.app.financeiro.payments.provider.PaymentProviderFactory;
import com.app.financeiro.payments.provider.SandboxProvider;
import com.app.financeiro.payments.repository.WebhookEventRepository;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Webhooks validados, idempotentes e sem confiar apenas no corpo da notificação. */
@Service
public class WebhookService {

    private final WebhookEventRepository eventRepository;
    private final PaymentProviderFactory providerFactory;
    private final SandboxProvider sandboxProvider;
    private final SubscriptionService subscriptionService;

    public WebhookService(
        WebhookEventRepository eventRepository,
        PaymentProviderFactory providerFactory,
        SandboxProvider sandboxProvider,
        SubscriptionService subscriptionService
    ) {
        this.eventRepository = eventRepository;
        this.providerFactory = providerFactory;
        this.sandboxProvider = sandboxProvider;
        this.subscriptionService = subscriptionService;
    }

    public Result process(String providerName, String xRequestId, String xSignature,
                          boolean signatureValid, Map<String, Object> body) {
        if (!signatureValid) {
            throw new DomainException("INVALID_WEBHOOK_SIGNATURE", "Assinatura do webhook inválida");
        }
        String topic = body.get("type") == null ? "" : String.valueOf(body.get("type"));
        Object data = body.get("data");
        String resourceId = data instanceof Map<?, ?> map && map.get("id") != null
            ? String.valueOf(map.get("id")) : "";
        if (topic.isBlank() || resourceId.isBlank()) {
            throw new DomainException("INVALID_WEBHOOK", "Notificação sem tipo ou recurso");
        }

        String eventId = (xRequestId == null ? "no-request-id" : xRequestId)
            + ":" + topic + ":" + resourceId;
        if (eventRepository.existsById(eventId)) {
            return new Result(true, "DUPLICATE", "Evento já processado");
        }

        String outcome;
        if ("subscription_preapproval".equals(topic)) {
            // Consulta o recurso na API do provedor: nunca confia apenas no corpo.
            PaymentProvider provider = "SANDBOX".equals(providerName)
                ? sandboxProvider : providerFactory.current();
            PaymentProvider.ProviderStatus status = provider.confirm(resourceId);
            subscriptionService.applyProviderStatus(resourceId, status);
            outcome = status.status().name();
        } else {
            // payment / subscription_authorized_payment: registrados, sem alterar acesso sozinhos.
            outcome = "IGNORED";
        }
        eventRepository.save(new WebhookEvent(eventId, providerName, topic, resourceId, outcome));
        return new Result(false, "PROCESSED", outcome);
    }

    public record Result(boolean duplicate, String result, String outcome) {
    }
}
