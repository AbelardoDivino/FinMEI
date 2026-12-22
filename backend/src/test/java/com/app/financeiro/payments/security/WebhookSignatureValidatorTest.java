package com.app.financeiro.payments.security;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Garante que o manifesto siga a ordem exigida pelo Mercado Pago. */
class WebhookSignatureValidatorTest {

    private static final String SECRET = "secret-de-teste-webhook";

    private final WebhookSignatureValidator validator =
        new WebhookSignatureValidator(SECRET);

    private String assinaturaConformeDocumentacao(String requestId, String dataId, long ts) throws Exception {
        String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8))) {
            hex.append(String.format("%02x", b & 0xff));
        }
        return "ts=" + ts + ",v1=" + hex;
    }

    @Test
    void aceitaAssinaturaNoFormatoDaDocumentacao() throws Exception {
        String signature = assinaturaConformeDocumentacao("req-123", "sub-456", 1704908010L);
        assertTrue(validator.valid(signature, "req-123", "sub-456"));
    }

    @Test
    void rejeitaAssinaturaComIdERequestIdInvertidos() throws Exception {
        // Bug anterior: "id:" recebia o request-id e "request-id:" recebia o data.id.
        String manifestInvertido =
            "id:req-123;request-id:sub-456;ts:1704908010";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(manifestInvertido.getBytes(StandardCharsets.UTF_8))) {
            hex.append(String.format("%02x", b & 0xff));
        }
        assertFalse(validator.valid("ts=1704908010,v1=" + hex, "req-123", "sub-456"));
    }

    @Test
    void rejeitaSemSecretOuSemHeader() {
        assertFalse(new WebhookSignatureValidator("").valid("ts=1,v1=abc", "req", "sub"));
        assertFalse(validator.valid(null, "req", "sub"));
        assertFalse(validator.valid("ts=1", "req", "sub"));
    }

    @Test
    void assinaturaDeTesteEValidaPeloMesmoValidador() {
        long ts = 1704908010L;
        String signature = validator.signForTesting("req-123", "sub-456", ts);
        assertTrue(validator.valid(signature, "req-123", "sub-456"));
    }
}
