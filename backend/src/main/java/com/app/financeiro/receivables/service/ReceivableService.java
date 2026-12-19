package com.app.financeiro.receivables.service;

import com.app.financeiro.categories.model.Category;
import com.app.financeiro.categories.repository.CategoryRepository;
import com.app.financeiro.clients.model.Client;
import com.app.financeiro.clients.service.ClientService;
import com.app.financeiro.receivables.dto.ReceivableRequest;
import com.app.financeiro.receivables.dto.ReceivableResponse;
import com.app.financeiro.receivables.model.Receivable;
import com.app.financeiro.receivables.model.ReceivableStatus;
import com.app.financeiro.receivables.repository.ReceivableRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Ciclo de cobrança: marcar como recebido cria UMA entrada vinculada, sem duplicar receita. */
@Service
public class ReceivableService {

    private final ReceivableRepository repository;
    private final ClientService clientService;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;

    public ReceivableService(
        ReceivableRepository repository,
        ClientService clientService,
        CategoryRepository categoryRepository,
        TransactionRepository transactionRepository,
        AuditService auditService
    ) {
        this.repository = repository;
        this.clientService = clientService;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
    }

    public List<ReceivableResponse> list(String workspaceId) {
        return repository.findByWorkspaceIdOrderByDueDateAsc(workspaceId).stream()
            .map(ReceivableResponse::from).toList();
    }

    public ReceivableResponse create(String workspaceId, ReceivableRequest request) {
        Client client = clientService.owned(workspaceId, request.clientId());
        Receivable rec = new Receivable(
            workspaceId, client.getId(), client.getName(), request.description().trim(),
            request.amount(), request.dueDate());
        rec.setUpdatedBy(workspaceId);
        return ReceivableResponse.from(repository.save(rec));
    }

    public ReceivableResponse markReceived(String workspaceId, String actorId, String id) {
        Receivable rec = owned(workspaceId, id);
        if (rec.getStatus() == ReceivableStatus.RECEIVED) return ReceivableResponse.from(rec);

        rec.setStatus(ReceivableStatus.RECEIVED);
        rec.setUpdatedBy(actorId);
        rec.setUpdatedAt(Instant.now());
        repository.save(rec);

        boolean alreadyLinked = transactionRepository.findByUserId(workspaceId).stream()
            .anyMatch(tx -> id.equals(tx.getLinkedReceivableId()));
        if (!alreadyLinked && rec.getLinkedTransactionId() == null) {
            Category category = incomeCategory(workspaceId);
            Transaction tx = new Transaction(
                workspaceId, TransactionType.INCOME,
                "Recebimento: " + rec.getDescription(), rec.getAmount(),
                category.getId(), category.getName(), TransactionStatus.RECEIVED,
                LocalDate.now(java.time.ZoneOffset.UTC), rec.getClientId(), null);
            tx.setLinkedReceivableId(id);
            Transaction saved = transactionRepository.save(tx);
            rec.setLinkedTransactionId(saved.getId());
            repository.save(rec);
        }
        auditService.log(workspaceId, "RECEIVABLE_MARKED_RECEIVED");
        return ReceivableResponse.from(rec);
    }

    public ReceivableResponse cancel(String workspaceId, String actorId, String id) {
        Receivable rec = owned(workspaceId, id);
        rec.setStatus(ReceivableStatus.CANCELLED);
        rec.setUpdatedBy(actorId);
        rec.setUpdatedAt(Instant.now());
        repository.save(rec);
        auditService.log(workspaceId, "RECEIVABLE_CANCELLED");
        return ReceivableResponse.from(rec);
    }

    public void delete(String workspaceId, String id) {
        owned(workspaceId, id);
        repository.deleteByIdAndWorkspaceId(id, workspaceId);
    }

    private Receivable owned(String workspaceId, String id) {
        return repository.findByIdAndWorkspaceId(id, workspaceId)
            .orElseThrow(() -> new DomainException("RECEIVABLE_NOT_FOUND", "Cobrança não encontrada"));
    }

    private Category incomeCategory(String workspaceId) {
        return categoryRepository.findByUserId(workspaceId).stream()
            .filter(c -> c.getKind() == TransactionType.INCOME)
            .findFirst()
            .orElseThrow(() -> new DomainException("CATEGORY_NOT_FOUND", "Nenhuma categoria de entrada"));
    }
}
