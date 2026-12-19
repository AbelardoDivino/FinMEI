package com.app.financeiro.auth.service;

import com.app.financeiro.auth.dto.ForgotPasswordRequest;
import com.app.financeiro.auth.dto.LoginRequest;
import com.app.financeiro.auth.dto.RegisterRequest;
import com.app.financeiro.auth.dto.ResetPasswordRequest;
import com.app.financeiro.auth.model.PasswordResetToken;
import com.app.financeiro.auth.model.RefreshToken;
import com.app.financeiro.auth.repository.PasswordResetTokenRepository;
import com.app.financeiro.auth.repository.RefreshTokenRepository;
import com.app.financeiro.auth.security.BruteForceGuard;
import com.app.financeiro.auth.security.CookieService;
import com.app.financeiro.auth.security.JwtService;
import com.app.financeiro.auth.security.TokenHasher;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.TaxRegime;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordResetTokenRepository resetTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private TokenHasher tokenHasher;
    @Mock private CookieService cookieService;
    @Mock private BruteForceGuard bruteForceGuard;
    @Mock private AuditService auditService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;

    private AuthService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new AuthService(
            userRepository, refreshTokenRepository, resetTokenRepository,
            passwordEncoder, jwtService, tokenHasher, cookieService,
            bruteForceGuard, auditService, 7, 30
        );
        user = new User("Maria", "maria@teste.com", "$2a$10$hash", TaxRegime.MEI);
        user.setId("u1");
    }

    @Test
    void registerNormalizaEmailEHashDaSenha() {
        when(userRepository.existsByEmail("maria@teste.com")).thenReturn(false);
        when(passwordEncoder.encode("senha12345")).thenReturn("$2a$10$novohash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User savedUser = inv.getArgument(0);
            savedUser.setId("generated-id");
            return savedUser;
        });

        var result = service.register(
            new RegisterRequest(" Maria ", " MARIA@TESTE.COM ", "senha12345", "MEI"));

        assertEquals("maria@teste.com", result.email());
        assertEquals("Maria", result.name());
        assertEquals(TaxRegime.MEI, result.taxRegime());
        verify(passwordEncoder).encode("senha12345");
        verify(auditService).log("generated-id", "REGISTER");
    }

    @Test
    void registerRejeitaEmailDuplicado() {
        when(userRepository.existsByEmail("maria@teste.com")).thenReturn(true);

        DomainException ex = assertThrows(DomainException.class, () ->
            service.register(new RegisterRequest("Maria", "maria@teste.com", "senha12345", "MEI")));

        assertEquals("EMAIL_ALREADY_USED", ex.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginComSenhaErradaFalhaERegistraTentativa() {
        when(userRepository.findByEmail("maria@teste.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("errada", "$2a$10$hash")).thenReturn(false);

        DomainException ex = assertThrows(DomainException.class, () ->
            service.login(new LoginRequest("maria@teste.com", "errada"), response));

        assertEquals("INVALID_CREDENTIALS", ex.getCode());
        verify(bruteForceGuard).recordFailure("maria@teste.com");
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void loginBemSucedidoEmiteSessaoComCookiesHttpOnly() {
        when(userRepository.findByEmail("maria@teste.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senha12345", "$2a$10$hash")).thenReturn(true);
        when(jwtService.generateAccessToken("u1")).thenReturn("jwt-token");
        when(jwtService.getAccessTokenSeconds()).thenReturn(900L);
        when(tokenHasher.hash(anyString())).thenReturn("refresh-hash");

        var result = service.login(new LoginRequest("maria@teste.com", "senha12345"), response);

        assertEquals("maria@teste.com", result.user().email());
        assertEquals(900L, result.expiresInSeconds());
        verify(cookieService).setAccess(eq(response), eq("jwt-token"), any(Duration.class));
        verify(cookieService).setRefresh(eq(response), anyString(), any(Duration.class));
        verify(cookieService).setCsrf(response);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
        verify(bruteForceGuard).clear("maria@teste.com");
    }

    @Test
    void refreshRevogaTokenAntesEmitirNovo() {
        RefreshToken old = new RefreshToken("u1", "hash-antigo", Instant.now().plusSeconds(3600));
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("refresh_token", "bruto")});
        when(refreshTokenRepository.findByTokenHash("hash-antigo")).thenReturn(Optional.of(old));
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken("u1")).thenReturn("novo-jwt");
        when(jwtService.getAccessTokenSeconds()).thenReturn(900L);
        when(tokenHasher.hash(anyString())).thenAnswer(inv ->
            "bruto".equals(inv.getArgument(0)) ? "hash-antigo" : "novo-hash");

        service.refresh(request, response);

        assertTrue(old.isRevoked(), "token antigo deve ser revogado (rotação)");
        verify(refreshTokenRepository).save(old);
        verify(refreshTokenRepository).save(argThat(t -> !t.isRevoked()));
    }

    @Test
    void refreshRejeitaTokenRevogado() {
        RefreshToken revoked = new RefreshToken("u1", "hash", Instant.now().plusSeconds(3600));
        revoked.setRevoked(true);
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("refresh_token", "bruto")});
        when(tokenHasher.hash("bruto")).thenReturn("hash");
        when(refreshTokenRepository.findByTokenHash("hash")).thenReturn(Optional.of(revoked));

        assertThrows(DomainException.class, () -> service.refresh(request, response));
        verify(jwtService, never()).generateAccessToken(anyString());
    }

    @Test
    void forgotPasswordNaoRevelaSeEmailExiste() {
        when(userRepository.findByEmail("ninguem@teste.com")).thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
            service.forgotPassword(new ForgotPasswordRequest("ninguem@teste.com")));
        verify(resetTokenRepository, never()).save(any());
    }

    @Test
    void resetPasswordMarcaTokenUsadoERevogaSessoes() {
        PasswordResetToken reset = new PasswordResetToken(
            "u1", "reset-hash", Instant.now().plusSeconds(600));
        RefreshToken session = new RefreshToken("u1", "sessao", Instant.now().plusSeconds(3600));
        when(tokenHasher.hash("bruto")).thenReturn("reset-hash");
        when(resetTokenRepository.findByTokenHash("reset-hash")).thenReturn(Optional.of(reset));
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("novaSenha123")).thenReturn("$2a$10$novohash");
        when(refreshTokenRepository.findByUserId("u1")).thenReturn(List.of(session));

        service.resetPassword(new ResetPasswordRequest("bruto", "novaSenha123"));

        assertTrue(reset.isUsed());
        assertTrue(session.isRevoked());
        assertEquals("$2a$10$novohash", user.getPasswordHash());
        verify(refreshTokenRepository).saveAll(anyList());
    }

    @Test
    void resetPasswordRejeitaTokenExpirado() {
        PasswordResetToken expired = new PasswordResetToken(
            "u1", "reset-hash", Instant.now().minusSeconds(10));
        when(tokenHasher.hash("bruto")).thenReturn("reset-hash");
        when(resetTokenRepository.findByTokenHash("reset-hash")).thenReturn(Optional.of(expired));

        DomainException ex = assertThrows(DomainException.class, () ->
            service.resetPassword(new ResetPasswordRequest("bruto", "novaSenha123")));
        assertEquals("INVALID_TOKEN", ex.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void contaPendenteDeExclusaoNaoConsegueEntrar() {
        user.setAccountStatus(AccountStatus.PENDING_DELETION);
        when(userRepository.findByEmail("maria@teste.com")).thenReturn(Optional.of(user));

        assertThrows(DomainException.class, () ->
            service.login(new LoginRequest("maria@teste.com", "senha12345"), response));
        verify(cookieService, never()).setAccess(any(), anyString(), any());
    }
}
