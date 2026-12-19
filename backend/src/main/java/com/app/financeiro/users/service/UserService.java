package com.app.financeiro.users.service;

import com.app.financeiro.auth.model.RefreshToken;
import com.app.financeiro.auth.repository.RefreshTokenRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.dto.UpdateUserRequest;
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Identidade do usuário sempre vem do contexto autenticado, nunca do cliente. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditService auditService;

    public UserService(
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditService = auditService;
    }

    public UserResponse me(String userId) {
        return UserResponse.from(find(userId));
    }

    public UserResponse update(String userId, UpdateUserRequest request) {
        User user = find(userId);
        user.setName(request.name().trim());
        if (request.taxRegime() != null) user.setTaxRegime(request.taxRegime());
        User saved = userRepository.save(user);
        auditService.log(userId, "PROFILE_UPDATED");
        return UserResponse.from(saved);
    }

    /** Exclusão solicitada: marca como pendente; purga conforme política de retenção (decisão em aberto). */
    public UserResponse requestDeletion(String userId) {
        User user = find(userId);
        user.setAccountStatus(AccountStatus.PENDING_DELETION);
        User saved = userRepository.save(user);

        List<RefreshToken> tokens = refreshTokenRepository.findByUserId(userId);
        tokens.forEach(token -> token.setRevoked(true));
        if (!tokens.isEmpty()) refreshTokenRepository.saveAll(tokens);

        auditService.log(userId, "ACCOUNT_DELETION_REQUESTED");
        return UserResponse.from(saved);
    }

    private User find(String userId) {
        return userRepository.findById(userId).orElseThrow(DomainException::userNotFound);
    }
}
