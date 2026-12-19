package com.app.financeiro.subscriptions.service;

import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.dto.PlanResponse;
import com.app.financeiro.subscriptions.model.Plan;
import com.app.financeiro.subscriptions.repository.PlanRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** Catálogo versionado na coleção `plans`. Preços e limites nunca vêm do frontend. */
@Service
public class PlanService {

    private static final List<Plan> CATALOG = List.of(
        new Plan(
            "PREMIUM_MONTHLY", "Premium", new BigDecimal("29.90"), "MONTHLY",
            List.of("Controle financeiro completo", "Registro de entradas e despesas", "Dashboard e indicadores"),
            1
        ),
        new Plan(
            "PREMIUM_PLUS_MONTHLY", "Premium Plus", new BigDecimal("40.99"), "MONTHLY",
            List.of("Todos os recursos Premium", "Até 10 contas para operar em equipe"),
            10
        )
    );

    private final PlanRepository repository;

    public PlanService(PlanRepository repository) {
        this.repository = repository;
    }

    public List<PlanResponse> list() {
        ensureCatalog();
        return repository.findAll().stream()
            .filter(Plan::isActive)
            .map(PlanResponse::from)
            .toList();
    }

    public Plan findActive(String code) {
        ensureCatalog();
        return repository.findByCodeAndActiveTrue(code)
            .orElseThrow(() -> new DomainException("PLAN_NOT_FOUND", "Plano não encontrado"));
    }

    /** Limite de contas da equipe conforme o plano — usado na Fase 6 (assinaturas). */
    public int teamAccountLimit(String code) {
        return findActive(code).getTeamAccountLimit();
    }

    private void ensureCatalog() {
        if (repository.count() > 0) return;
        CATALOG.forEach(repository::save);
    }
}
