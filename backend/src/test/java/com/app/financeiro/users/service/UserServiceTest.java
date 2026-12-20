package com.app.financeiro.users.service;

import com.app.financeiro.auth.model.RefreshToken;
import com.app.financeiro.auth.repository.RefreshTokenRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.dto.UpdateUserRequest;
import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.TaxRegime;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private com.app.financeiro.transactions.repository.TransactionRepository transactionRepository;
    @Mock private com.app.financeiro.categories.repository.CategoryRepository categoryRepository;
    @Mock private com.app.financeiro.clients.repository.ClientRepository clientRepository;
    @Mock private com.app.financeiro.receivables.repository.ReceivableRepository receivableRepository;
    @Mock private com.app.financeiro.taxes.repository.TaxReservationRepository taxReservationRepository;
    @Mock private com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository virtualSalaryRepository;
    @Mock private com.app.financeiro.dailybudget.repository.DailyBudgetRepository dailyBudgetRepository;
    @Mock private com.app.financeiro.subscriptions.repository.SubscriptionRepository subscriptionRepository;
    @Mock private com.app.financeiro.users.repository.ConsentRepository consentRepository;
    @Mock private com.app.financeiro.users.repository.PrivacyRequestRepository privacyRequestRepository;
    @Mock private AuditService auditService;

    private UserService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new UserService(userRepository, refreshTokenRepository, transactionRepository,
            categoryRepository, clientRepository, receivableRepository, taxReservationRepository,
            virtualSalaryRepository, dailyBudgetRepository, subscriptionRepository,
            consentRepository, privacyRequestRepository, auditService, "1.0");
        user = new User("Maria", "maria@teste.com", "hash", TaxRegime.MEI);
        user.setId("u1");
    }

    @Test
    void meUsaSomenteIdAutenticado() {
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));

        var result = service.me("u1");

        assertEquals("u1", result.id());
        assertEquals("maria@teste.com", result.email());
        verify(userRepository).findById("u1");
        verify(userRepository, never()).findAll();
    }

    @Test
    void usuarioInexistenteRetornaErroSemVazarDados() {
        when(userRepository.findById("outro")).thenReturn(Optional.empty());

        DomainException ex = assertThrows(DomainException.class, () -> service.me("outro"));
        assertEquals("USER_NOT_FOUND", ex.getCode());
    }

    @Test
    void solicitacaoDeExclusaoMarcaPendenteERevogaSessoes() {
        RefreshToken session = new RefreshToken("u1", "hash", Instant.now().plusSeconds(3600));
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(refreshTokenRepository.findByUserId("u1")).thenReturn(List.of(session));
        when(privacyRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = service.requestDeletion("u1");

        assertEquals(AccountStatus.PENDING_DELETION, result.accountStatus());
        assertTrue(session.isRevoked());
        verify(auditService).log("u1", "ACCOUNT_DELETION_REQUESTED");
    }

    @Test
    void atualizacaoNaoAlteraEmailNemSenha() {
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update("u1", new UpdateUserRequest("Maria updated", TaxRegime.AUTONOMO));

        assertEquals("Maria updated", user.getName());
        assertEquals("maria@teste.com", user.getEmail());
        assertEquals("hash", user.getPasswordHash());
        assertEquals(TaxRegime.AUTONOMO, user.getTaxRegime());
    }

    @Test
    void exportacaoUsaWorkspaceDoTitularENaoIncluiSenha() {
        user.setWorkspaceId("ws-u1");
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(transactionRepository.findByUserId("ws-u1")).thenReturn(List.of());
        when(categoryRepository.findByUserId("ws-u1")).thenReturn(List.of());
        when(clientRepository.findByWorkspaceIdOrderByNameAsc("ws-u1")).thenReturn(List.of());
        when(receivableRepository.findByWorkspaceIdOrderByDueDateAsc("ws-u1")).thenReturn(List.of());
        when(taxReservationRepository.findByWorkspaceIdOrderByCompetenceDesc("ws-u1")).thenReturn(List.of());
        when(virtualSalaryRepository.findByUserIdOrderByCalculatedAtDesc(any(), any())).thenReturn(List.of());
        when(dailyBudgetRepository.findFirstByUserIdOrderByCalculatedAtDesc("ws-u1")).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByWorkspaceIdOrderByCreatedAtDesc("ws-u1")).thenReturn(Optional.empty());
        when(consentRepository.findByUserId("u1")).thenReturn(List.of());
        when(privacyRequestRepository.findByUserIdOrderByCreatedAtDesc("u1")).thenReturn(List.of());

        var export = service.exportData("u1");

        assertTrue(export.containsKey("perfil"));
        assertFalse(export.toString().contains("passwordHash"));
        verify(transactionRepository).findByUserId("ws-u1");
        verify(transactionRepository, never()).findByUserId("ws-outro");
        verify(auditService).log("u1", "DATA_EXPORTED");
    }

    @Test
    void consentimentoERegistradoComVersaoEFinalidade() {
        when(consentRepository.findByUserIdAndKey("u1", "analytics")).thenReturn(Optional.empty());
        when(consentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = service.updateConsent("u1", "analytics", true);

        assertTrue(result.enabled());
        assertEquals("1.0", result.version());
        assertTrue(result.purpose().contains("Métricas"));
        verify(auditService).log("u1", "CONSENT_UPDATED_analytics");
    }

    @Test
    void tipoDeSolicitacaoInvalidoERejeitado() {
        assertThrows(DomainException.class, () -> service.createRequest("u1", "INVALID"));
        verifyNoInteractions(privacyRequestRepository);
    }
}
