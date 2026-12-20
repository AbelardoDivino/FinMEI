package com.app.financeiro.auth.service;

import com.app.financeiro.auth.dto.AuthResponse;
import com.app.financeiro.auth.dto.ForgotPasswordRequest;
import com.app.financeiro.auth.dto.LoginRequest;
import com.app.financeiro.auth.dto.MobileAuthResponse;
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
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.TaxRegime;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.util.WebUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenHasher tokenHasher;
    private final CookieService cookieService;
    private final BruteForceGuard bruteForceGuard;
    private final AuditService auditService;
    private final long refreshTokenDays;
    private final long passwordResetMinutes;

    public AuthService(
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordResetTokenRepository resetTokenRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        TokenHasher tokenHasher,
        CookieService cookieService,
        BruteForceGuard bruteForceGuard,
        AuditService auditService,
        @Value("${security.jwt.refresh-token-days:7}") long refreshTokenDays,
        @Value("${security.jwt.password-reset-minutes:30}") long passwordResetMinutes
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenHasher = tokenHasher;
        this.cookieService = cookieService;
        this.bruteForceGuard = bruteForceGuard;
        this.auditService = auditService;
        this.refreshTokenDays = refreshTokenDays;
        this.passwordResetMinutes = passwordResetMinutes;
    }

    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw DomainException.emailAlreadyUsed();
        }
        User user = new User(
            request.name().trim(),
            email,
            passwordEncoder.encode(request.password()),
            parseRegime(request.taxRegime())
        );
        String id = UUID.randomUUID().toString();
        user.setId(id);
        user.setWorkspaceId(id);
        User saved = userRepository.save(user);
        auditService.log(saved.getId(), "REGISTER");
        return UserResponse.from(saved);
    }

    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        User user = authenticate(request);
        return issueSession(user, response);
    }

    /** Login para apps: devolve tokens no corpo (cookie é inacessível no Flutter Web). */
    public MobileAuthResponse mobileLogin(LoginRequest request) {
        User user = authenticate(request);
        return issueMobileSession(user);
    }

    /** Renovação para apps com rotação do refresh token. */
    public MobileAuthResponse mobileRefresh(String rawRefresh) {
        if (rawRefresh == null || rawRefresh.isBlank()) throw DomainException.invalidToken();
        RefreshToken token = refreshTokenRepository.findByTokenHash(tokenHasher.hash(rawRefresh))
            .orElseThrow(DomainException::invalidToken);
        if (!token.isActive()) throw DomainException.invalidToken();
        User user = userRepository.findById(token.getUserId())
            .orElseThrow(DomainException::invalidToken);
        token.setRevoked(true);
        refreshTokenRepository.save(token);
        auditService.log(user.getId(), "TOKEN_REFRESH");
        return issueMobileSession(user);
    }

    private User authenticate(LoginRequest request) {
        String email = normalize(request.email());
        bruteForceGuard.checkAllowed(email);
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> {
                bruteForceGuard.recordFailure(email);
                return DomainException.invalidCredentials();
            });
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())
            || user.getAccountStatus() == AccountStatus.DELETED) {
            bruteForceGuard.recordFailure(email);
            throw DomainException.invalidCredentials();
        }
        bruteForceGuard.clear(email);
        auditService.log(user.getId(), "LOGIN");
        return user;
    }

    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String raw = readCookie(request, CookieService.REFRESH);
        if (raw == null) throw DomainException.invalidToken();

        String hash = tokenHasher.hash(raw);
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(DomainException::invalidToken);
        if (!token.isActive()) throw DomainException.invalidToken();

        User user = userRepository.findById(token.getUserId())
            .orElseThrow(DomainException::invalidToken);

        // Rotação: revoga o token usado antes de emitir um novo par.
        token.setRevoked(true);
        refreshTokenRepository.save(token);

        auditService.log(user.getId(), "TOKEN_REFRESH");
        return issueSession(user, response);
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String raw = readCookie(request, CookieService.REFRESH);
        if (raw != null) {
            refreshTokenRepository.findByTokenHash(tokenHasher.hash(raw)).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
                auditService.log(token.getUserId(), "LOGOUT");
            });
        }
        cookieService.clearAll(response);
    }

    /** Não revela se o e-mail existe; token de uso único e expirável. */
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(normalize(request.email())).ifPresent(user -> {
            String raw = newToken();
            PasswordResetToken token = new PasswordResetToken(
                user.getId(),
                tokenHasher.hash(raw),
                Instant.now().plusSeconds(passwordResetMinutes * 60)
            );
            resetTokenRepository.save(token);
            auditService.log(user.getId(), "PASSWORD_RESET_REQUESTED");
            // Em produção: enviar `raw` por provedor de e-mail transacional (decisão em aberto).
        });
    }

    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = resetTokenRepository.findByTokenHash(tokenHasher.hash(request.token()))
            .orElseThrow(DomainException::invalidToken);
        if (!token.isValid()) throw DomainException.invalidToken();

        User user = userRepository.findById(token.getUserId())
            .orElseThrow(DomainException::invalidToken);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        token.setUsed(true);
        resetTokenRepository.save(token);

        revokeAllRefreshTokens(user.getId());
        auditService.log(user.getId(), "PASSWORD_RESET_COMPLETED");
    }

    private MobileAuthResponse issueMobileSession(User user) {
        String access = jwtService.generateAccessToken(user.getId());
        String refresh = newToken();
        Duration accessAge = Duration.ofSeconds(jwtService.getAccessTokenSeconds());
        Duration refreshAge = Duration.ofDays(refreshTokenDays);
        refreshTokenRepository.save(new RefreshToken(
            user.getId(), tokenHasher.hash(refresh), Instant.now().plus(refreshAge)));
        return new MobileAuthResponse(
            UserResponse.from(user), access, refresh, accessAge.toSeconds());
    }

    private AuthResponse issueSession(User user, HttpServletResponse response) {
        String access = jwtService.generateAccessToken(user.getId());
        String refresh = newToken();
        Duration accessAge = Duration.ofSeconds(jwtService.getAccessTokenSeconds());
        Duration refreshAge = Duration.ofDays(refreshTokenDays);

        refreshTokenRepository.save(new RefreshToken(
            user.getId(),
            tokenHasher.hash(refresh),
            Instant.now().plus(refreshAge)
        ));

        cookieService.setAccess(response, access, accessAge);
        cookieService.setRefresh(response, refresh, refreshAge);
        cookieService.setCsrf(response);

        return new AuthResponse(UserResponse.from(user), accessAge.toSeconds());
    }

    private void revokeAllRefreshTokens(String userId) {
        List<RefreshToken> tokens = refreshTokenRepository.findByUserId(userId);
        tokens.forEach(token -> token.setRevoked(true));
        if (!tokens.isEmpty()) refreshTokenRepository.saveAll(tokens);
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String newToken() {
        return UUID.randomUUID().toString() + UUID.randomUUID();
    }

    private String readCookie(HttpServletRequest request, String name) {
        var cookie = WebUtils.getCookie(request, name);
        return cookie == null ? null : cookie.getValue();
    }

    private TaxRegime parseRegime(String value) {
        if (value == null || value.isBlank()) return TaxRegime.NAO_INFORMADO;
        try {
            return TaxRegime.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return TaxRegime.NAO_INFORMADO;
        }
    }
}
