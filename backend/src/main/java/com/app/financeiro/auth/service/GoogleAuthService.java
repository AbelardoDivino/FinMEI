package com.app.financeiro.auth.service;

import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.model.TaxRegime;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Jwk;
import io.jsonwebtoken.security.JwkSet;
import io.jsonwebtoken.security.Jwks;
import io.jsonwebtoken.security.PublicJwk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Login com Google. Valida o id_token contra as chaves públicas do Google e
 * cria/vincula o usuário local. Nenhuma credencial do Google fica no cliente.
 */
@Service
public class GoogleAuthService {

    private static final Logger log = LoggerFactory.getLogger(GoogleAuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final RestClient restClient;

    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;
    private final Set<String> allowedAudiences;
    private final String tokenUri;
    private final String jwksUri;

    /** Tokens de troca de uso único para o Flutter Web (curta duração). */
    private final Map<String, ExchangeEntry> exchangeTokens = new ConcurrentHashMap<>();

    public GoogleAuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        AuditService auditService,
        @Value("${app.google.client-id:}") String clientId,
        @Value("${app.google.client-secret:}") String clientSecret,
        @Value("${app.google.redirect-uri:http://localhost:8081/login/oauth2/code/google}") String redirectUri,
        @Value("${app.google.allowed-client-ids:}") String allowedClientIds,
        @Value("${app.google.token-uri:https://oauth2.googleapis.com/token}") String tokenUri,
        @Value("${app.google.jwks-uri:https://www.googleapis.com/oauth2/v3/certs}") String jwksUri
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.restClient = RestClient.create();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
        this.tokenUri = tokenUri;
        this.jwksUri = jwksUri;

        Set<String> audiences = new HashSet<>();
        if (clientId != null && !clientId.isBlank()) audiences.add(clientId);
        if (allowedClientIds != null && !allowedClientIds.isBlank()) {
            Arrays.stream(allowedClientIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(audiences::add);
        }
        this.allowedAudiences = Collections.unmodifiableSet(audiences);
    }

    public boolean isConfigured() {
        return clientId != null && !clientId.isBlank();
    }

    public String getClientId() {
        return clientId;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    /** URL para onde o navegador é enviado ao clicar em "Entrar com Google". */
    public String authorizationUrl(String state) {
        return "https://accounts.google.com/o/oauth2/v2/auth"
            + "?client_id=" + encode(clientId)
            + "&redirect_uri=" + encode(redirectUri)
            + "&response_type=code"
            + "&scope=" + encode("openid email profile")
            + "&state=" + encode(state)
            + "&access_type=online"
            + "&prompt=select_account";
    }

    /** Troca o código de autorização recebido pelo callback pelo id_token. */
    public String exchangeCodeForIdToken(String code) {
        if (clientSecret == null || clientSecret.isBlank()) {
            throw DomainException.invalidToken();
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("code", code);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("redirect_uri", redirectUri);
        form.add("grant_type", "authorization_code");

        Map<?, ?> body = restClient.post()
            .uri(tokenUri)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(Map.class);

        Object idToken = body == null ? null : body.get("id_token");
        if (!(idToken instanceof String token) || token.isBlank()) {
            throw DomainException.invalidToken();
        }
        return token;
    }

    /** Valida assinatura, emissor, audiência, expiração e e-mail verificado. */
    public GoogleProfile verify(String idToken) {
        if (idToken == null || idToken.isBlank()) throw DomainException.invalidToken();
        if (allowedAudiences.isEmpty()) throw DomainException.invalidToken();

        try {
            String kid = keyId(idToken);
            Object raw = jwkSet().get(kid);
            if (!(raw instanceof Jwk<?> jwk) || !(jwk instanceof PublicJwk<?> publicJwk)) {
                throw DomainException.invalidToken();
            }
            PublicKey key = publicJwk.toKey();

            Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(idToken)
                .getPayload();

            String issuer = claims.getIssuer();
            if (!"https://accounts.google.com".equals(issuer) && !"accounts.google.com".equals(issuer)) {
                throw DomainException.invalidToken();
            }
            if (Collections.disjoint(audiences(claims.get("aud")), allowedAudiences)) {
                throw DomainException.invalidToken();
            }
            if (!Boolean.TRUE.equals(claims.get("email_verified", Boolean.class))) {
                throw DomainException.invalidToken();
            }
            String sub = claims.getSubject();
            String email = claims.get("email", String.class);
            if (sub == null || sub.isBlank() || email == null || email.isBlank()) {
                throw DomainException.invalidToken();
            }
            String name = Optional.ofNullable(claims.get("name", String.class)).orElse(email);
            return new GoogleProfile(sub, email.trim().toLowerCase(java.util.Locale.ROOT), name);
        } catch (DomainException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Falha ao validar id_token do Google: {}", e.getMessage());
            throw DomainException.invalidToken();
        }
    }

    /** Cria o usuário local na primeira vez; vincula pelo sub ou pelo e-mail verificado. */
    public User findOrCreate(GoogleProfile profile) {
        User user = userRepository.findByGoogleSub(profile.sub()).orElse(null);
        if (user == null) {
            user = userRepository.findByEmail(profile.email()).orElse(null);
            if (user != null) {
                user.setGoogleSub(profile.sub());
                user = userRepository.save(user);
            } else {
                user = new User(
                    profile.name(),
                    profile.email(),
                    passwordEncoder.encode(UUID.randomUUID().toString() + UUID.randomUUID()),
                    TaxRegime.NAO_INFORMADO
                );
                user.setGoogleSub(profile.sub());
                String id = UUID.randomUUID().toString();
                user.setId(id);
                user.setWorkspaceId(id);
                user = userRepository.save(user);
            }
            auditService.log(user.getId(), "GOOGLE_ACCOUNT_LINKED");
        }
        return user;
    }

    private JwkSet jwkSet() {
        String json = restClient.get().uri(jwksUri).retrieve().body(String.class);
        return Jwks.setParser().build().parse(json);
    }

    private String keyId(String idToken) {
        String[] parts = idToken.split("\\.");
        if (parts.length < 2) throw DomainException.invalidToken();
        String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        var matcher = java.util.regex.Pattern
            .compile("\"kid\"\\s*:\\s*\"([^\"]+)\"")
            .matcher(headerJson);
        if (!matcher.find()) throw DomainException.invalidToken();
        return matcher.group(1);
    }

    private Set<String> audiences(Object raw) {
        Set<String> result = new HashSet<>();
        if (raw instanceof String value) result.add(value);
        else if (raw instanceof Collection<?> values) values.forEach(v -> result.add(String.valueOf(v)));
        return result;
    }

    private String encode(String value) {
        return java.net.URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    /** Cria um ticket de uso único para entregar a sessão ao Flutter Web. */
    public String createExchangeToken(String userId) {
        String token = UUID.randomUUID().toString() + UUID.randomUUID();
        exchangeTokens.put(token, new ExchangeEntry(userId, Instant.now().plusSeconds(300)));
        return token;
    }

    /** Consome o ticket de uso único e devolve o usuário associado. */
    public User consumeExchangeToken(String token) {
        ExchangeEntry entry = exchangeTokens.remove(token);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            throw DomainException.invalidToken();
        }
        return userRepository.findById(entry.userId())
            .orElseThrow(DomainException::invalidToken);
    }

    private record ExchangeEntry(String userId, Instant expiresAt) {
    }

    public record GoogleProfile(String sub, String email, String name) {
    }
}
