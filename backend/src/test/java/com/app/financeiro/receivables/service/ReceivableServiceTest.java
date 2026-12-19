package com.app.financeiro.receivables.service;

import com.app.financeiro.categories.model.Category;
import com.app.financeiro.categories.repository.CategoryRepository;
import com.app.financeiro.clients.model.Client;
import com.app.financeiro.clients.service.ClientService;
import com.app.financeiro.receivables.model.Receivable;
import com.app.financeiro.receivables.model.ReceivableStatus;
import com.app.financeiro.receivables.repository.ReceivableRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReceivableServiceTest {

    @Mock private ReceivableRepository repository;
    @Mock private ClientService clientService;
    @Mock private CategoryRepository categoryRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AuditService auditService;

    private ReceivableService service;

    @BeforeEach
    void setUp() {
        service = new ReceivableService(repository, clientService,
            categoryRepository, transactionRepository, auditService);
    }

    private Receivable receivable() {
        Receivable rec = new Receivable("ws", "c1", "Cliente", "Projeto",
            new BigDecimal("450.00"), LocalDate.of(2026, 12, 28));
        rec.setId("r1");
        return rec;
    }

    private void prepare() {
        when(repository.findByIdAndWorkspaceId("r1", "ws")).thenReturn(Optional.of(receivable()));
        Category cat = new Category("ws", "Serviços", "#0B6E62", TransactionType.INCOME);
        cat.setId("cat1");
        when(categoryRepository.findByUserId("ws")).thenReturn(List.of(cat));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId("tx1");
            return tx;
        });
    }

    @Test
    void marcarRecebidoCriaUmaEntradaVinculada() {
        prepare();
        when(transactionRepository.findByUserId("ws")).thenReturn(List.of());

        service.markReceived("ws", "ator", "r1");

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals("r1", captor.getValue().getLinkedReceivableId());
        assertEquals(new BigDecimal("450.00"), captor.getValue().getAmount());
        assertEquals("ws", captor.getValue().getUserId());
        verify(auditService).log("ws", "RECEIVABLE_MARKED_RECEIVED");
    }

    @Test
    void recebivelJaRecebidoNaoDuplicaReceita() {
        Receivable rec = receivable();
        rec.setStatus(ReceivableStatus.RECEIVED);
        when(repository.findByIdAndWorkspaceId("r1", "ws")).thenReturn(Optional.of(rec));

        service.markReceived("ws", "ator", "r1");

        verify(transactionRepository, never()).save(any());
    }

    @Test
    void transacaoVinculadaExistenteNaoERecriada() {
        Receivable rec = receivable();
        when(repository.findByIdAndWorkspaceId("r1", "ws")).thenReturn(Optional.of(rec));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        Transaction existente = new Transaction("ws", TransactionType.INCOME, "Recebimento",
            new BigDecimal("450.00"), "cat1", "Serviços",
            com.app.financeiro.transactions.model.TransactionStatus.RECEIVED,
            LocalDate.now(), null, null);
        existente.setLinkedReceivableId("r1");
        when(transactionRepository.findByUserId("ws")).thenReturn(List.of(existente));

        service.markReceived("ws", "ator", "r1");

        verify(transactionRepository, never()).save(any());
    }
}
