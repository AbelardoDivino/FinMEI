package com.app.financeiro.auth.security;

import com.app.financeiro.shared.exceptions.DomainException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proteção contra força bruta em memória (MVP). Em produção com múltiplas instâncias,
 * substituir por Redis com contador e TTL.
 */
@Component
public class BruteForceGuard {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 15 * 60;

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void checkAllowed(String email) {
        Attempt attempt = attempts.get(normalize(email));
        if (attempt != null && attempt.count >= MAX_ATTEMPTS
            && attempt.firstFailure.plusSeconds(WINDOW_SECONDS).isAfter(Instant.now())) {
            throw DomainException.tooManyAttempts();
        }
    }

    public void recordFailure(String email) {
        String key = normalize(email);
        attempts.compute(key, (k, current) -> {
            if (current == null || current.firstFailure.plusSeconds(WINDOW_SECONDS).isBefore(Instant.now())) {
                return new Attempt(1, Instant.now());
            }
            return new Attempt(current.count + 1, current.firstFailure);
        });
    }

    public void clear(String email) {
        attempts.remove(normalize(email));
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private record Attempt(int count, Instant firstFailure) {
    }
}
