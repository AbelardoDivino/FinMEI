package com.app.financeiro.payments.provider;

import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.model.SubscriptionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Integração com Assinaturas do Mercado Pago.
 * Endpoints e tópicos conforme documentação oficial:
 * POST /preapproval, GET /preapproval/{id}; tópicos subscription_preapproval etc.
 * Nenhuma credencial é inventada — sem token configurado, a criação falha explicitamente.
 */
@Component
public class MercadoPagoProvider implements PaymentProvider {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoProvider.class);

    private final RestClient client;
    private final String accessToken;
    private final String apiUrl;
    private final String webBaseUrl;
    private final String backUrl;
    private final String sandboxPayerEmail;

    public MercadoPagoProvider(
        @Value("${mercadopago.access-token:}") String accessToken,
        @Value("${mercadopago.api-url:https://api.mercadopago.com}") String apiUrl,
        @Value("${app.web-base-url:http://localhost:3000}") String webBaseUrl,
        @Value("${mercadopago.back-url:}") String backUrl,
        @Value("${mercadopago.sandbox-payer-email:}") String sandboxPayerEmail
    ) {
        this.accessToken = accessToken;
        this.apiUrl = apiUrl;
        this.webBaseUrl = webBaseUrl;
        this.backUrl = backUrl;
        this.sandboxPayerEmail = sandboxPayerEmail;
        this.client = RestClient.builder().baseUrl(apiUrl).build();
    }

    @Override
    public String name() {
        return "MERCADO_PAGO";
    }

    @Override
    public Checkout createCheckout(String planCode, String workspaceId, String email,
                                   BigDecimalAmount amount, String notificationUrl) {
        requireCredentials();
        Map<String, Object> recurring = Map.of(
            "frequency", 1,
            "frequency_type", "months",
            "transaction_amount", new BigDecimal(amount.value()),
            "currency_id", "BRL"
        );
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("reason", "FinMEI " + planCode);
        body.put("auto_recurring", recurring);
        // No sandbox o MP só aceita usuários de teste como payer.
        String payer = sandboxPayerEmail == null || sandboxPayerEmail.isBlank()
            ? email : sandboxPayerEmail;
        body.put("payer_email", payer);
        body.put("external_reference", workspaceId);
        body.put("back_url", backUrl == null || backUrl.isBlank()
            ? webBaseUrl + "/plans" : backUrl);
        if (notificationUrl != null && !notificationUrl.isBlank()) {
            body.put("notification_url", notificationUrl);
        }

        Map<?, ?> response;
        try {
            response = client.post()
                .uri("/preapproval")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
        } catch (HttpStatusCodeException e) {
            log.warn("Mercado Pago rejeitou /preapproval ({}): {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new DomainException("PAYMENT_PROVIDER_ERROR", "Não foi possível criar a assinatura no provedor");
        } catch (Exception e) {
            log.warn("Falha ao chamar /preapproval: {}", e.getMessage());
            throw new DomainException("PAYMENT_PROVIDER_ERROR", "Não foi possível criar a assinatura no provedor");
        }
        if (response == null || response.get("id") == null) {
            throw new DomainException("PAYMENT_PROVIDER_ERROR", "Resposta inválida do provedor");
        }
        String id = String.valueOf(response.get("id"));
        String initPoint = response.get("init_point") == null ? "" : String.valueOf(response.get("init_point"));
        return new Checkout(id, initPoint);
    }

    @Override
    public ProviderStatus confirm(String providerSubscriptionId) {
        requireCredentials();
        Map<?, ?> response;
        try {
            response = client.get()
                .uri("/preapproval/{id}", providerSubscriptionId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        } catch (Exception e) {
            throw new DomainException("PAYMENT_PROVIDER_ERROR", "Não foi possível consultar a assinatura no provedor");
        }
        if (response == null) {
            throw new DomainException("PAYMENT_PROVIDER_ERROR", "Assinatura não encontrada no provedor");
        }
        String status = response.get("status") == null ? "pending" : String.valueOf(response.get("status"));
        return new ProviderStatus(mapStatus(status), parseDate(response.get("start_date")),
            parseDate(response.get("end_date")));
    }

    private void requireCredentials() {
        if (accessToken == null || accessToken.isBlank()) {
            throw new DomainException("PAYMENT_PROVIDER_UNAVAILABLE",
                "Mercado Pago não configurado (MERCADO_PAGO_ACCESS_TOKEN ausente)");
        }
    }

    private SubscriptionStatus mapStatus(String status) {
        return switch (status.toLowerCase(java.util.Locale.ROOT)) {
            case "authorized" -> SubscriptionStatus.ACTIVE;
            case "pending" -> SubscriptionStatus.PENDING;
            case "cancelled" -> SubscriptionStatus.CANCELLED;
            case "paused" -> SubscriptionStatus.PAUSED;
            case "expired" -> SubscriptionStatus.EXPIRED;
            default -> SubscriptionStatus.PENDING;
        };
    }

    private LocalDate parseDate(Object value) {
        if (value == null) return null;
        try {
            return LocalDate.parse(String.valueOf(value).substring(0, 10));
        } catch (Exception e) {
            return null;
        }
    }
}
