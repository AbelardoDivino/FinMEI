package com.app.financeiro.categories.service;

import com.app.financeiro.categories.dto.CategoryRequest;
import com.app.financeiro.categories.model.Category;
import com.app.financeiro.categories.repository.CategoryRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.transactions.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock private CategoryRepository repository;
    @Mock private AuditService auditService;

    private CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(repository, auditService);
    }

    @Test
    void criaCategoriasPadraoApenasUmaVezPorUsuario() {
        when(repository.countByUserId("u1")).thenReturn(0L, 1L);
        when(repository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.findByUserId("u1")).thenAnswer(inv -> List.of());

        service.list("u1");
        service.list("u1");

        verify(repository, times(5)).save(any(Category.class));
    }

    @Test
    void categoriaDuplicadaMesmoComCaseDiferenteERejeitada() {
        when(repository.countByUserId("u1")).thenReturn(1L);
        when(repository.findByUserId("u1")).thenReturn(List.of(
            new Category("u1", "Serviços", "#0B6E62", TransactionType.INCOME)));

        DomainException ex = assertThrows(DomainException.class, () ->
            service.create("u1", new CategoryRequest("serviços", "#0B6E62", TransactionType.INCOME)));

        assertEquals("CATEGORY_ALREADY_EXISTS", ex.getCode());
        verify(repository, never()).save(any());
    }
}
