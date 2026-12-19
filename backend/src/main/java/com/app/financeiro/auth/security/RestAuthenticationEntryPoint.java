package com.app.financeiro.auth.security;

import com.app.financeiro.shared.api.JsonResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Resposta 401 padronizada para endpoints privados sem sessão válida. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
        HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException authException
    ) throws IOException {
        JsonResponses.writeError(response, 401, "UNAUTHORIZED", "Autenticação necessária");
    }
}
