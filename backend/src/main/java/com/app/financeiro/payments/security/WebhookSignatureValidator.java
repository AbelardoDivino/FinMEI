package com.app.financeiro.payments.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/** Valida x-signature do Mercado Pago (HMAC SHA256) conforme documentação oficial. */
@Component
public class WebhookSignatureValidator {

    private final String secret;

    public WebhookSignatureValidator(
        @Value("${mercadopago.webhook-secret:}") String secret
    ) {
        this.secret = secret;
    }

    public boolean valid(String xSignature, String xRequestId, String dataId) {
        if (secret == null || secret.isBlank() || xSignature == null || dataId == null) return false;
        String ts = extract(xSignature, "ts");
        String v1 = extract(xSignature, "v1");
        if (ts == null || v1 == null) return false;
        // Manifesto conforme documentação oficial do Mercado Pago:
        // id:[data.id];request-id:[x-request-id];ts:[ts]
        String manifest = "id:" + dataId
            + ";request-id:" + (xRequestId == null ? "" : xRequestId) + ";ts:" + ts;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
            String expected = toHex(hash);
            return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                v1.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    /** Usado apenas pelo endpoint de simulação em desenvolvimento. */
    public String signForTesting(String xRequestId, String dataId, long ts) {
        if (secret == null || secret.isBlank()) return "";
        String manifest = "id:" + dataId + ";request-id:" + xRequestId + ";ts:" + ts;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "ts=" + ts + ",v1=" + toHex(mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return "";
        }
    }

    private String extract(String header, String key) {
        for (String part : header.split(",")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && key.equals(pair[0])) return pair[1];
        }
        return null;
    }

    private String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }
}
