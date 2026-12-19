package com.app.financeiro.categories.service;

import com.app.financeiro.categories.dto.CategoryRequest;
import com.app.financeiro.categories.dto.CategoryResponse;
import com.app.financeiro.categories.model.Category;
import com.app.financeiro.categories.repository.CategoryRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.transactions.model.TransactionType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/** Categorias padrão são criadas sob demanda para cada usuário. */
@Service
public class CategoryService {

    private static final List<Category> DEFAULTS = List.of(
        new Category(null, "Serviços", "#0B6E62", TransactionType.INCOME),
        new Category(null, "Consultoria", "#1D5D8F", TransactionType.INCOME),
        new Category(null, "Ferramentas", "#9A5B00", TransactionType.EXPENSE),
        new Category(null, "Transporte", "#6B4FA0", TransactionType.EXPENSE),
        new Category(null, "Uso pessoal", "#B42318", TransactionType.EXPENSE)
    );

    private final CategoryRepository repository;
    private final AuditService auditService;

    public CategoryService(CategoryRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    public List<CategoryResponse> list(String userId) {
        ensureDefaults(userId);
        return repository.findByUserId(userId).stream().map(CategoryResponse::from).toList();
    }

    public CategoryResponse create(String userId, CategoryRequest request) {
        ensureDefaults(userId);
        String name = request.name().trim();
        boolean exists = repository.findByUserId(userId).stream()
            .anyMatch(c -> c.getName().equalsIgnoreCase(name));
        if (exists) {
            throw new DomainException("CATEGORY_ALREADY_EXISTS", "Categoria já existe para este usuário");
        }
        Category saved = repository.save(new Category(
            userId, name, request.color(), request.kind()));
        auditService.log(userId, "CATEGORY_CREATED");
        return CategoryResponse.from(saved);
    }

    /** Usada internamente para validar a categoria informada na movimentação. */
    public Category findOwned(String userId, String categoryId) {
        return repository.findByIdAndUserId(categoryId, userId)
            .orElseThrow(() -> new DomainException("CATEGORY_NOT_FOUND", "Categoria não encontrada"));
    }

    private void ensureDefaults(String userId) {
        if (repository.countByUserId(userId) > 0) return;
        DEFAULTS.forEach(defaultCategory -> repository.save(new Category(
            userId, defaultCategory.getName(), defaultCategory.getColor(), defaultCategory.getKind())));
    }
}
