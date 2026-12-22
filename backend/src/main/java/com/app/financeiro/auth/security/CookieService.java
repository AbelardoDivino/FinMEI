package com.app.financeiro.auth.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/**
 * Tokens em cookies HttpOnly/Secure/SameSite. O frontend nunca lê access/refresh tokens.
 * O cookie CSRF é legível pelo frontend (não HttpOnly) para double-submit.
 */
@Component
public class CookieService {

    public static final String ACCESS = "access_token";
    public static final String REFRESH = "refresh_token";
    public static final String CSRF = "csrf_token";

    private final boolean secure;
    private final String sameSite;

    public CookieService(
        @Value("${security.cookies.secure:false}") boolean secure,
        @Value("${security.cookies.same-site:Lax}") String sameSite
    ) {
        // SameSite=None exige Secure (ex.: Web na Vercel chamando API na Render).
        this.secure = secure || "None".equalsIgnoreCase(sameSite);
        this.sameSite = sameSite;
    }

    public void setAccess(HttpServletResponse response, String token, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, base(ACCESS, token).httpOnly(true).maxAge(maxAge).build().toString());
    }

    public void setRefresh(HttpServletResponse response, String token, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, base(REFRESH, token).httpOnly(true).maxAge(maxAge).build().toString());
    }

    public void setCsrf(HttpServletResponse response) {
        ResponseCookie cookie = base(CSRF, UUID.randomUUID().toString())
            .httpOnly(false)
            .maxAge(Duration.ofDays(7))
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void clearAll(HttpServletResponse response) {
        for (String name : new String[]{ACCESS, REFRESH, CSRF}) {
            response.addHeader(HttpHeaders.SET_COOKIE,
                base(name, "").httpOnly(!name.equals(CSRF)).maxAge(Duration.ZERO).build().toString());
        }
    }

    private ResponseCookie.ResponseCookieBuilder base(String name, String value) {
        return ResponseCookie.from(name, value)
            .httpOnly(true)
            .secure(secure)
            .sameSite(sameSite)
            .path("/");
    }
}
