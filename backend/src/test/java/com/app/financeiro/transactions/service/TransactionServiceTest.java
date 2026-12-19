package com.app.financeiro.transactions.service;

import com.app.financeiro.categories.model.Category;
import com.app.financeiro.categories.service.CategoryService;
import com.app.financeiro.shared.api.PageResponse;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.transactions.dto.TransactionRequest;
import com.app.financeiro.transactions.dto.TransactionResponse;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository repository;
    @Mock private CategoryService categoryService;
    @Mock private MongoTemplate mongoTemplate;
    @Mock private AuditService auditService;

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(repository, categoryService, mongoTemplate, auditService);
    }

    private TransactionRequest request(TransactionType type, TransactionStatus status, String amount) {
        return new TransactionRequest(type, "Serviço", new BigDecimal(amount), "cat1", status,
            LocalDate.of(2026, 12, 18), null, null);
    }

    private Category category() {
        Category category = new Category("user-A", "Serviços", "#0B6E62", TransactionType.INCOME);
        category.setId("cat1");
        return category;
    }

    @Test
    void listagemSempreFiltraPeloUsuarioAutenticado() {
        when(mongoTemplate.count(any(Query.class), eq(Transaction.class))).thenReturn(0L);
        when(mongoTemplate.find(any(Query.class), eq(Transaction.class))).thenReturn(List.of());

        service.list("user-A", null, null, null, null, null, 0, 10);

        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).count(captor.capture(), eq(Transaction.class));
        assertEquals("user-A", captor.getValue().getQueryObject().get("userId"));
    }

    @Test
    void criacaoResolveCategoriaNoBackendENaoContrustoNomeDoCliente() {
        when(categoryService.findOwned("user-A", "cat1"))
            .thenReturn(category());
        when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse result = service.create("user-A",
            request(TransactionType.INCOME, TransactionStatus.RECEIVED, "350.00"));

        assertEquals("Serviços", result.categoryName());
        assertEquals("350.00", result.amount());
        verify(repository).save(argThat(tx -> "user-A".equals(tx.getUserId())));
        verify(auditService).log("user-A", "TRANSACTION_CREATED");
    }

    @Test
    void usuarioNaoPodeAlterarOuExcluirMovimentacaoDeOutroUsuario() {
        Transaction alheia = new Transaction("user-B", TransactionType.INCOME, "Alheia",
            BigDecimal.TEN, "cat1", "Serviços", TransactionStatus.RECEIVED,
            LocalDate.of(2026, 12, 18), null, null);
        alheia.setId("tx-B");
        when(repository.findByIdAndUserId("tx-B", "user-A")).thenReturn(Optional.empty());

        assertThrows(DomainException.class, () -> service.get("user-A", "tx-B"));
        assertThrows(DomainException.class,
            () -> service.update("user-A", "tx-B", request(TransactionType.INCOME, TransactionStatus.RECEIVED, "1.00")));
        assertThrows(DomainException.class, () -> service.delete("user-A", "tx-B"));
        verify(repository, never()).save(any());
        verify(repository, never()).deleteByIdAndUserId(anyString(), anyString());
    }

    @Test
    void atualizacaoPreservaUserIdEAtualizaUpdatedAt() {
        Transaction propria = new Transaction("user-A", TransactionType.INCOME, "Original",
            BigDecimal.TEN, "cat1", "Serviços", TransactionStatus.RECEIVED,
            LocalDate.of(2026, 12, 18), null, null);
        propria.setId("tx1");
        when(repository.findByIdAndUserId("tx1", "user-A")).thenReturn(Optional.of(propria));
        when(categoryService.findOwned("user-A", "cat1"))
            .thenReturn(category());
        when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse result = service.update("user-A", "tx1",
            request(TransactionType.EXPENSE, TransactionStatus.PAID, "20.50"));

        ArgumentCaptor<Transaction> saved = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(saved.capture());
        assertEquals("user-A", saved.getValue().getUserId());
        assertNotNull(saved.getValue().getUpdatedAt());
        assertEquals("20.50", result.amount());
        assertEquals(TransactionType.EXPENSE, result.type());
        assertEquals(TransactionStatus.PAID, result.status());
    }

    @Test
    void paginaçãoNaoPermiteTamanhoMaiorQue100() {
        when(mongoTemplate.count(any(Query.class), eq(Transaction.class))).thenReturn(0L);
        when(mongoTemplate.find(any(Query.class), eq(Transaction.class))).thenReturn(List.of());

        PageResponse<TransactionResponse> page = service.list("user-A", null, null, null, null, null, 0, 500);

        assertEquals(100, page.size());
    }
}
