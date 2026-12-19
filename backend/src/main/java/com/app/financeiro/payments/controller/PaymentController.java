package com.app.financeiro.payments.controller;

import com.app.financeiro.payments.security.WebhookSignatureValidator;
import com.app.financeiro.payments.service.WebhookService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.model.Subscription;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;
import com.app.financeiro.subscriptions.repository.SubscriptionRepository;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final WebhookService webhookService;
    private final WebhookSignatureValidator signatureValidator;
    private final SubscriptionService subscriptionService;
    private final SubscriptionRepository subscriptionRepository;
    private final boolean devEntitlements;

    public PaymentController(
        WebhookService webhookService,
        WebhookSignatureValidator signatureValidator,
        SubscriptionService subscriptionService,
        SubscriptionRepository subscriptionRepository,
        @Value("${app.dev-entitlements:false}") boolean devEntitlements
    ) {
        this.webhookService = webhookService;
        this.signatureValidator = signatureValidator;
        this.subscriptionService = subscriptionService;
        this.subscriptionRepository = subscriptionRepository;
        this.devEntitlements = devEntitlements;
    }

    @PostMapping("/webhooks/mercadopago")
    public ApiResponse<WebhookService.Result> mercadoPago(
        @RequestHeader(value = "x-signature", required = false) String signature,
        @RequestHeader(value = "x-request-id", required = false) String requestId,
        @RequestBody Map<String, Object> body
    ) {
        Object data = body.get("data");
        String resourceId = data instanceof Map<?, ?> map && map.get("id") != null
            ? String.valueOf(map.get("id")) : "";
        boolean valid = signatureValidator.valid(signature, requestId, resourceId);
        return ApiResponse.ok(webhookService.process("MERCADO_PAGO", requestId, signature, valid, body));
    }

    @PostMapping("/webhooks/apple")
    public ApiResponse<Map<String, String>> apple(@RequestBody Map<String, Object> body) {
        // Apple In-App Purchase depende de credenciais e regras da loja — não implementado nesta fase.
        return ApiResponse.ok(Map.of("status", "NOT_IMPLEMENTED",
            "note", "Verificar regras da App Store antes de implementar"));
    }

    @PostMapping("/webhooks/google")
    public ApiResponse<Map<String, String>> google(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(Map.of("status", "NOT_IMPLEMENTED",
            "note", "Verificar regras do Google Play antes de implementar"));
    }

    /**
     * Simula apenas em DEV a confirmação assinada de um checkout sandbox.
     * Nunca aprova pagamento real e é desabilitado em produção.
     */
    @PostMapping("/sandbox/confirm")
    public ApiResponse<Map<String, String>> sandboxConfirm(@RequestBody SandboxConfirmRequest request) {
        if (!devEntitlements) {
            throw new DomainException("DEV_ENDPOINT_DISABLED", "Disponível apenas em desenvolvimento");
        }
        Subscription sub = subscriptionRepository.findByProviderSubscriptionId(request.providerSubscriptionId())
            .orElseThrow(() -> new DomainException("SUBSCRIPTION_NOT_FOUND", "Checkout sandbox não encontrado"));
        subscriptionService.applyProviderStatus(request.providerSubscriptionId(),
            new com.app.financeiro.payments.provider.PaymentProvider.ProviderStatus(
                SubscriptionStatus.ACTIVE, java.time.LocalDate.now(java.time.ZoneOffset.UTC),
                java.time.LocalDate.now(java.time.ZoneOffset.UTC).plusMonths(1)));
        return ApiResponse.ok(Map.of("status", "ACTIVE", "provider", "SANDBOX",
            "note", "Confirmação simulada em desenvolvimento — nenhum pagamento real"));
    }

    public record SandboxConfirmRequest(String providerSubscriptionId) {
    }
}
