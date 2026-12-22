package com.app.financeiro.auth.security;

import com.app.financeiro.shared.api.JsonResponses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.util.Set;

/** Proteção CSRF por double-submit cookie em operações que alteram estado. */
@Component
public class CsrfFilter extends OncePerRequestFilter {

    private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final String HEADER = "X-CSRF-Token";

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {

        // Autenticação por Bearer token não usa cookies: CSRF não se aplica.
        boolean bearer = request.getHeader("Authorization") != null
            && request.getHeader("Authorization").startsWith("Bearer ");
        String uri = request.getRequestURI();
        boolean tokenAuth = uri.startsWith("/api/v1/auth/mobile-")
            || uri.equals("/api/v1/auth/google")
            || uri.equals("/api/v1/auth/google-exchange");
        if (!uri.startsWith("/api/v1/") || SAFE.contains(request.getMethod())
            || bearer || tokenAuth) {
            filterChain.doFilter(request, response);
            return;
        }

        var cookie = WebUtils.getCookie(request, CookieService.CSRF);
        String header = request.getHeader(HEADER);
        if (cookie == null || header == null || !cookie.getValue().equals(header)) {
            JsonResponses.writeError(response, 403, "CSRF_INVALID", "Cabeçalho CSRF ausente ou inválido");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
