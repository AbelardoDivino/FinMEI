package com.app.financeiro.users.service;

import com.app.financeiro.auth.model.RefreshToken;
import com.app.financeiro.auth.repository.RefreshTokenRepository;
import com.app.financeiro.categories.repository.CategoryRepository;
import com.app.financeiro.clients.repository.ClientRepository;
import com.app.financeiro.dailybudget.repository.DailyBudgetRepository;
import com.app.financeiro.receivables.repository.ReceivableRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.repository.SubscriptionRepository;
import com.app.financeiro.taxes.repository.TaxReservationRepository;
import com.app.financeiro.transactions.dto.TransactionResponse;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.users.dto.ConsentResponse;
import com.app.financeiro.users.dto.PrivacyRequestResponse;
import com.app.financeiro.users.dto.UpdateUserRequest;
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.Consent;
import com.app.financeiro.users.model.PrivacyRequest;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.ConsentRepository;
import com.app.financeiro.users.repository.PrivacyRequestRepository;
import com.app.financeiro.users.repository.UserRepository;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Identidade e direitos do titular: sempre a partir do contexto autenticado. */
@Service
public class UserService {

    private static final Set<String> ALLOWED_REQUESTS =
        Set.of("ACCESS", "EXPORT", "CORRECTION", "DELETION");

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final ClientRepository clientRepository;
    private final ReceivableRepository receivableRepository;
    private final TaxReservationRepository taxReservationRepository;
    private final VirtualSalaryRepository virtualSalaryRepository;
    private final DailyBudgetRepository dailyBudgetRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final ConsentRepository consentRepository;
    private final PrivacyRequestRepository privacyRequestRepository;
    private final AuditService auditService;
    private final String consentVersion;

    public UserService(
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        TransactionRepository transactionRepository,
        CategoryRepository categoryRepository,
        ClientRepository clientRepository,
        ReceivableRepository receivableRepository,
        TaxReservationRepository taxReservationRepository,
        VirtualSalaryRepository virtualSalaryRepository,
        DailyBudgetRepository dailyBudgetRepository,
        SubscriptionRepository subscriptionRepository,
        ConsentRepository consentRepository,
        PrivacyRequestRepository privacyRequestRepository,
        AuditService auditService,
        @Value("${lgpd.consent-version:1.0}") String consentVersion
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.clientRepository = clientRepository;
        this.receivableRepository = receivableRepository;
        this.taxReservationRepository = taxReservationRepository;
        this.virtualSalaryRepository = virtualSalaryRepository;
        this.dailyBudgetRepository = dailyBudgetRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.consentRepository = consentRepository;
        this.privacyRequestRepository = privacyRequestRepository;
        this.auditService = auditService;
        this.consentVersion = consentVersion;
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

    /** Portabilidade: exporta somente dados do workspace do titular, sem senhas ou tokens. */
    public Map<String, Object> exportData(String userId) {
        User user = find(userId);
        String workspaceId = user.getWorkspaceId() == null ? userId : user.getWorkspaceId();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("perfil", UserResponse.from(user));
        data.put("transacoes", transactionRepository.findByUserId(workspaceId).stream()
            .map(TransactionResponse::from).toList());
        data.put("categorias", categoryRepository.findByUserId(workspaceId));
        data.put("clientes", clientRepository.findByWorkspaceIdOrderByNameAsc(workspaceId));
        data.put("recebiveis", receivableRepository.findByWorkspaceIdOrderByDueDateAsc(workspaceId));
        data.put("reservasFiscais", taxReservationRepository.findByWorkspaceIdOrderByCompetenceDesc(workspaceId));
        data.put("salariosVirtuais", virtualSalaryRepository.findByUserIdOrderByCalculatedAtDesc(
            workspaceId, org.springframework.data.domain.PageRequest.of(0, 1000,
                org.springframework.data.domain.Sort.by(
                    org.springframework.data.domain.Sort.Direction.DESC, "calculatedAt"))));
        data.put("limitesDiarios", dailyBudgetRepository.findFirstByUserIdOrderByCalculatedAtDesc(workspaceId)
            .map(List::of).orElseGet(List::of));
        data.put("assinatura", subscriptionRepository.findFirstByWorkspaceIdOrderByCreatedAtDesc(workspaceId)
            .orElse(null));
        data.put("consentimentos", consents(userId));
        data.put("solicitacoesPrivacidade", privacyRequests(userId));
        data.put("nota", "Exportação gerada a partir do titular autenticado. Não inclui senhas, tokens ou dados de outros usuários.");
        auditService.log(userId, "DATA_EXPORTED");
        return data;
    }

    /** Exclusão solicitada: marca pendente e revoga sessões; purga segue política de retenção. */
    public UserResponse requestDeletion(String userId) {
        User user = find(userId);
        user.setAccountStatus(AccountStatus.PENDING_DELETION);
        User saved = userRepository.save(user);

        List<RefreshToken> tokens = refreshTokenRepository.findByUserId(userId);
        tokens.forEach(token -> token.setRevoked(true));
        if (!tokens.isEmpty()) refreshTokenRepository.saveAll(tokens);

        createRequest(userId, "DELETION");
        auditService.log(userId, "ACCOUNT_DELETION_REQUESTED");
        return UserResponse.from(saved);
    }

    public List<ConsentResponse> consents(String userId) {
        return consentRepository.findByUserId(userId).stream().map(ConsentResponse::from).toList();
    }

    public ConsentResponse updateConsent(String userId, String key, boolean enabled) {
        Consent consent = consentRepository.findByUserIdAndKey(userId, key)
            .orElseGet(() -> new Consent(userId, key, enabled, consentVersion, purposeOf(key)));
        consent.setEnabled(enabled);
        consent.setVersion(consentVersion);
        consent.setPurpose(purposeOf(key));
        consent.setUpdatedAt(java.time.Instant.now());
        ConsentResponse result = ConsentResponse.from(consentRepository.save(consent));
        auditService.log(userId, "CONSENT_UPDATED_" + key);
        return result;
    }

    public List<PrivacyRequestResponse> privacyRequests(String userId) {
        return privacyRequestRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(PrivacyRequestResponse::from).toList();
    }

    public PrivacyRequestResponse createRequest(String userId, String type) {
        if (type == null || !ALLOWED_REQUESTS.contains(type)) {
            throw new DomainException("INVALID_REQUEST_TYPE", "Tipo de solicitação inválido");
        }
        PrivacyRequest request = privacyRequestRepository.save(new PrivacyRequest(userId, type));
        auditService.log(userId, "PRIVACY_REQUEST_" + type);
        return PrivacyRequestResponse.from(request);
    }

    private String purposeOf(String key) {
        return switch (key) {
            case "analytics" -> "Métricas agregadas de uso do painel, sem dados financeiros";
            case "marketing" -> "Comunicações opcionais sobre o produto";
            default -> "Finalidade não especificada";
        };
    }

    private User find(String userId) {
        return userRepository.findById(userId).orElseThrow(DomainException::userNotFound);
    }
}
