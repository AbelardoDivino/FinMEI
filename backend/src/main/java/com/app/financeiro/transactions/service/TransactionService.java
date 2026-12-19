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
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Toda consulta é filtrada pelo userId autenticado — isolamento garantido no backend. */
@Service
public class TransactionService {

    private final TransactionRepository repository;
    private final CategoryService categoryService;
    private final MongoTemplate mongoTemplate;
    private final AuditService auditService;

    public TransactionService(
        TransactionRepository repository,
        CategoryService categoryService,
        MongoTemplate mongoTemplate,
        AuditService auditService
    ) {
        this.repository = repository;
        this.categoryService = categoryService;
        this.mongoTemplate = mongoTemplate;
        this.auditService = auditService;
    }

    public PageResponse<TransactionResponse> list(
        String userId,
        TransactionType type,
        TransactionStatus status,
        String categoryId,
        LocalDate from,
        LocalDate to,
        int page,
        int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));

        Query query = new Query(Criteria.where("userId").is(userId));
        if (type != null) query.addCriteria(Criteria.where("type").is(type));
        if (status != null) query.addCriteria(Criteria.where("status").is(status));
        if (categoryId != null && !categoryId.isBlank()) {
            query.addCriteria(Criteria.where("categoryId").is(categoryId));
        }
        if (from != null && to != null) {
            query.addCriteria(Criteria.where("transactionDate").gte(from).lte(to));
        } else if (from != null) {
            query.addCriteria(Criteria.where("transactionDate").gte(from));
        } else if (to != null) {
            query.addCriteria(Criteria.where("transactionDate").lte(to));
        }

        long total = mongoTemplate.count(Query.of(query).limit(0).skip(0), Transaction.class);
        query.with(Sort.by(Sort.Order.desc("transactionDate"), Sort.Order.desc("createdAt")))
            .skip((long) safePage * safeSize)
            .limit(safeSize);

        List<TransactionResponse> items = mongoTemplate.find(query, Transaction.class).stream()
            .map(TransactionResponse::from)
            .toList();
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public TransactionResponse get(String userId, String id) {
        return TransactionResponse.from(findOwned(userId, id));
    }

    public TransactionResponse create(String userId, TransactionRequest request) {
        Category category = categoryService.findOwned(userId, request.categoryId());
        Transaction tx = new Transaction(
            userId, request.type(), request.description().trim(), request.amount(),
            category.getId(), category.getName(), request.status(), request.transactionDate(),
            request.clientId(), request.notes()
        );
        Transaction saved = repository.save(tx);
        auditService.log(userId, "TRANSACTION_CREATED");
        return TransactionResponse.from(saved);
    }

    public TransactionResponse update(String userId, String id, TransactionRequest request) {
        Transaction tx = findOwned(userId, id);
        Category category = categoryService.findOwned(userId, request.categoryId());

        tx.setType(request.type());
        tx.setDescription(request.description().trim());
        tx.setAmount(request.amount());
        tx.setCategoryId(category.getId());
        tx.setCategoryName(category.getName());
        tx.setStatus(request.status());
        tx.setTransactionDate(request.transactionDate());
        tx.setClientId(request.clientId());
        tx.setNotes(request.notes());
        tx.setUpdatedAt(Instant.now());

        Transaction saved = repository.save(tx);
        auditService.log(userId, "TRANSACTION_UPDATED");
        return TransactionResponse.from(saved);
    }

    public void delete(String userId, String id) {
        findOwned(userId, id); // garante propriedade antes de excluir
        repository.deleteByIdAndUserId(id, userId);
        auditService.log(userId, "TRANSACTION_DELETED");
    }

    private Transaction findOwned(String userId, String id) {
        return repository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new DomainException("TRANSACTION_NOT_FOUND", "Movimentação não encontrada"));
    }
}
