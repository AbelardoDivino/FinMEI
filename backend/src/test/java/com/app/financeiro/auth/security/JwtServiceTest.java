package com.app.financeiro.auth.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "segredo-de-teste-com-pelo-menos-32-bytes-0123456789abcdef";

    @Test
    void geraEInterpretaTokenValido() {
        JwtService service = new JwtService(SECRET, 900);

        String token = service.generateAccessToken("user-123");

        assertEquals("user-123", service.parseSubject(token));
        assertEquals(900L, service.getAccessTokenSeconds());
    }

    @Test
    void tokenExpiradoERejeitado() {
        JwtService service = new JwtService(SECRET, -10);

        String token = service.generateAccessToken("user-123");

        assertThrows(Exception.class, () -> service.parseSubject(token));
    }

    @Test
    void tokenAlteradoERejeitado() {
        JwtService service = new JwtService(SECRET, 900);
        String token = service.generateAccessToken("user-123");
        // Altera a assinatura sem mudar o tamanho do token.
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1)
            + (last == 'A' ? 'B' : 'A');

        assertThrows(Exception.class, () -> service.parseSubject(tampered));
    }
}
