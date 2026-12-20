package com.app.financeiro.auth.controller;

import com.app.financeiro.auth.dto.AuthResponse;
import com.app.financeiro.auth.dto.ForgotPasswordRequest;
import com.app.financeiro.auth.dto.LoginRequest;
import com.app.financeiro.auth.dto.MobileAuthResponse;
import com.app.financeiro.auth.dto.RegisterRequest;
import com.app.financeiro.auth.dto.ResetPasswordRequest;
import com.app.financeiro.auth.security.CookieService;
import com.app.financeiro.auth.service.AuthService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final CookieService cookieService;
    private final UserService userService;

    public AuthController(AuthService authService, CookieService cookieService, UserService userService) {
        this.authService = authService;
        this.cookieService = cookieService;
        this.userService = userService;
    }

    /**
     * Consulta de sessão pública: retorna 200 com data null para visitantes.
     * Se o access token expirou mas o refresh é válido, renova a sessão no backend
     * (rotação) e devolve o usuário — o frontend nunca precisa "chutar" um refresh.
     */
    @GetMapping("/session")
    public ApiResponse<UserResponse> session(
        Authentication authentication,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        boolean anonymous = authentication == null
            || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken;
        if (!anonymous) {
            return ApiResponse.ok(userService.me(authentication.getName()));
        }
        try {
            AuthResponse renewed = authService.refresh(request, response);
            return ApiResponse.ok(renewed.user());
        } catch (DomainException ignored) {
            return ApiResponse.ok(null);
        }
    }

    @GetMapping("/csrf")
    public ApiResponse<Map<String, String>> csrf(HttpServletResponse response) {
        cookieService.setCsrf(response);
        return ApiResponse.ok(Map.of("status", "ok"));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(authService.register(request), "Conta criada com sucesso"));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
        @Valid @RequestBody LoginRequest request,
        HttpServletResponse response
    ) {
        return ApiResponse.ok(authService.login(request, response), "Sessão iniciada");
    }

    @PostMapping("/mobile-login")
    public ApiResponse<MobileAuthResponse> mobileLogin(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.mobileLogin(request), "Sessão iniciada");
    }

    @PostMapping("/mobile-refresh")
    public ApiResponse<MobileAuthResponse> mobileRefresh(
        @RequestBody MobileRefreshRequest request
    ) {
        return ApiResponse.ok(authService.mobileRefresh(request.refreshToken()), "Sessão renovada");
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        return ApiResponse.ok(authService.refresh(request, response), "Sessão renovada");
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return ApiResponse.ok(null, "Sessão encerrada");
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ApiResponse.ok(null, "Se o e-mail estiver cadastrado, um link será enviado");
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.ok(null, "Senha redefinida com sucesso");
    }

    public record MobileRefreshRequest(String refreshToken) {
    }
}
