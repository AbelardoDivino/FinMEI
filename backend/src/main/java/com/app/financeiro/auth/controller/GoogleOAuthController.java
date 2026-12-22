package com.app.financeiro.auth.controller;

import com.app.financeiro.auth.dto.MobileAuthResponse;
import com.app.financeiro.auth.service.AuthService;
import com.app.financeiro.auth.service.GoogleAuthService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Login com Google: fluxo de redirecionamento (Web/Flutter Web) e id_token (apps). */
@RestController
public class GoogleOAuthController {

    private static final String STATE_COOKIE = "oauth_state";
    private static final String REDIRECT_COOKIE = "oauth_redirect";

    private final GoogleAuthService googleAuthService;
    private final AuthService authService;
    private final String webBaseUrl;
    private final boolean secureCookies;
    private final Set<String> allowedRedirects;

    public GoogleOAuthController(
        GoogleAuthService googleAuthService,
        AuthService authService,
        @Value("${app.web-base-url:http://localhost:3000}") String webBaseUrl,
        @Value("${security.cookies.secure:false}") boolean secureCookies,
        @Value("${app.cors.allowed-origins:http://localhost:3000}") String allowedOrigins
    ) {
        this.googleAuthService = googleAuthService;
        this.authService = authService;
        this.webBaseUrl = webBaseUrl;
        this.secureCookies = secureCookies;
        this.allowedRedirects = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toSet());
        this.allowedRedirects.add(webBaseUrl);
    }

    /** Inicia o fluxo: state anti-CSRF, destino permitido e redirect para o Google. */
    @GetMapping("/oauth2/authorization/google")
    public ResponseEntity<Void> authorize(
        @RequestParam(required = false) String redirect,
        HttpServletResponse response
    ) {
        if (!googleAuthService.isConfigured()) throw DomainException.invalidToken();
        String target = redirect != null && allowedRedirects.contains(redirect) ? redirect : webBaseUrl;
        String state = UUID.randomUUID().toString();
        response.addHeader(HttpHeaders.SET_COOKIE, stateCookie(STATE_COOKIE, state).toString());
        response.addHeader(HttpHeaders.SET_COOKIE, stateCookie(REDIRECT_COOKIE, target).toString());
        return redirect(googleAuthService.authorizationUrl(state));
    }

    /** Callback do Google: valida state, troca o código e cria a sessão do FinMEI. */
    @GetMapping("/login/oauth2/code/google")
    public ResponseEntity<Void> callback(
        @RequestParam(required = false) String code,
        @RequestParam(required = false) String state,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        try {
            var stateCookie = WebUtils.getCookie(request, STATE_COOKIE);
            if (code == null || code.isBlank() || state == null || state.isBlank()
                || stateCookie == null || !state.equals(stateCookie.getValue())) {
                throw DomainException.invalidToken();
            }
            response.addHeader(HttpHeaders.SET_COOKIE, stateCookie(STATE_COOKIE, "").maxAge(Duration.ZERO).build().toString());

            String idToken = googleAuthService.exchangeCodeForIdToken(code);
            GoogleAuthService.GoogleProfile profile = googleAuthService.verify(idToken);
            User user = googleAuthService.findOrCreate(profile);

            var redirectCookie = WebUtils.getCookie(request, REDIRECT_COOKIE);
            String target = redirectCookie == null ? webBaseUrl : redirectCookie.getValue();
            response.addHeader(HttpHeaders.SET_COOKIE, stateCookie(REDIRECT_COOKIE, "").maxAge(Duration.ZERO).build().toString());

            if (!webBaseUrl.equals(target)) {
                // Flutter Web: ticket de uso único, sem token na URL e sem cookies.
                String ticket = googleAuthService.createExchangeToken(user.getId());
                return redirect(target + "/#/login?googleExchange=" + ticket);
            }

            authService.issueSession(user, response);
            return redirect(webBaseUrl + "/dashboard");
        } catch (DomainException e) {
            return redirect(webBaseUrl + "/login?error=google");
        }
    }

    /** Apps nativos: enviam o id_token do google_sign_in e recebem tokens Bearer. */
    @PostMapping("/api/v1/auth/google")
    public ApiResponse<MobileAuthResponse> mobileGoogle(@RequestBody GoogleIdTokenRequest request) {
        GoogleAuthService.GoogleProfile profile = googleAuthService.verify(request.idToken());
        return ApiResponse.ok(authService.issueMobileSession(googleAuthService.findOrCreate(profile)),
            "Sessão iniciada com Google");
    }

    /** Flutter Web: troca o ticket de uso único pelos tokens Bearer. */
    @PostMapping("/api/v1/auth/google-exchange")
    public ApiResponse<MobileAuthResponse> exchange(@RequestBody GoogleExchangeRequest request) {
        User user = googleAuthService.consumeExchangeToken(request.exchangeToken());
        return ApiResponse.ok(authService.issueMobileSession(user), "Sessão iniciada com Google");
    }

    private ResponseEntity<Void> redirect(String location) {
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, location).build();
    }

    private ResponseCookie.ResponseCookieBuilder stateCookie(String name, String value) {
        return ResponseCookie.from(name, value)
            .httpOnly(true)
            .secure(secureCookies)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ofMinutes(5));
    }

    public record GoogleIdTokenRequest(String idToken) {
    }

    public record GoogleExchangeRequest(String exchangeToken) {
    }
}
