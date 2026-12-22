package com.app.financeiro.payments.controller;

import com.app.financeiro.payments.provider.SandboxProvider;
import com.app.financeiro.payments.security.WebhookSignatureValidator;
import com.app.financeiro.payments.service.WebhookService;
import com.app.financeiro.shared.api.GlobalExceptionHandler;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock private WebhookService webhookService;
    @Mock private WebhookSignatureValidator signatureValidator;
    @Mock private SubscriptionService subscriptionService;
    @Mock private SandboxProvider sandboxProvider;

    private MockMvc mockMvc(boolean devEntitlements) {
        return MockMvcBuilders
            .standaloneSetup(new PaymentController(
                webhookService, signatureValidator, subscriptionService, sandboxProvider, devEntitlements))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    private static final String BODY = """
        {"type":"subscription_preapproval","data":{"id":"sub-123"}}
        """;

    @Test
    void webhookRejeitaAssinaturaInvalida() throws Exception {
        when(signatureValidator.valid(anyString(), anyString(), eq("sub-123"))).thenReturn(false);
        when(webhookService.process(eq("MERCADO_PAGO"), anyString(), anyString(), eq(false), any()))
            .thenThrow(new DomainException("INVALID_WEBHOOK_SIGNATURE", "Assinatura do webhook inválida"));

        mockMvc(false).perform(post("/api/v1/payments/webhooks/mercadopago")
                .header("x-signature", "ts=1,v1=bad")
                .header("x-request-id", "req-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value("INVALID_WEBHOOK_SIGNATURE"));
    }

    @Test
    void webhookAssinadoValidoRetornaProcessado() throws Exception {
        when(signatureValidator.valid(anyString(), anyString(), eq("sub-123"))).thenReturn(true);
        when(webhookService.process(eq("MERCADO_PAGO"), anyString(), anyString(), eq(true), any()))
            .thenReturn(new WebhookService.Result(false, "PROCESSED", "ACTIVE"));

        mockMvc(false).perform(post("/api/v1/payments/webhooks/mercadopago")
                .header("x-signature", "ts=1,v1=ok")
                .header("x-request-id", "req-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.result").value("PROCESSED"))
            .andExpect(jsonPath("$.data.outcome").value("ACTIVE"));
    }

    @Test
    void appleEGoogleWebhooksNaoFingemImplementacao() throws Exception {
        mockMvc(false).perform(post("/api/v1/payments/webhooks/apple")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NOT_IMPLEMENTED"));
        mockMvc(false).perform(post("/api/v1/payments/webhooks/google")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NOT_IMPLEMENTED"));
    }

    @Test
    void simulacaoSandboxBloqueadaForaDeDesenvolvimento() throws Exception {
        mockMvc(false).perform(post("/api/v1/payments/sandbox/simulate-webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"providerSubscriptionId\":\"sub-123\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("DEV_ENDPOINT_DISABLED"));
    }
}
