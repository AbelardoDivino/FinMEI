package com.app.financeiro.dailybudget.service;

import com.app.financeiro.dailybudget.dto.DailyBudgetResponse;
import com.app.financeiro.dailybudget.model.DailyBudget;
import com.app.financeiro.dailybudget.repository.DailyBudgetRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Limite de planejamento: (saldo pessoal - despesas pessoais previstas) / dias restantes.
 * Reservas e caixa do negócio não entram como dinheiro livre.
 */
@Service
public class DailyBudgetService {

    private static final String PERSONAL_CATEGORY = "Uso pessoal";

    private final DailyBudgetRepository repository;
    private final VirtualSalaryRepository salaryRepository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;
    private final int defaultPeriodDays;

    public DailyBudgetService(
        DailyBudgetRepository repository,
        VirtualSalaryRepository salaryRepository,
        TransactionRepository transactionRepository,
        AuditService auditService,
        @Value("${finance.daily-budget.period-days}") int defaultPeriodDays
    ) {
        this.repository = repository;
        this.salaryRepository = salaryRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.defaultPeriodDays = Math.max(1, defaultPeriodDays);
    }

    public DailyBudgetResponse current(String userId) {
        return repository.findFirstByUserIdOrderByCalculatedAtDesc(userId)
            .map(DailyBudgetResponse::from)
            .orElseGet(() -> calculate(userId, null, null));
    }

    public DailyBudgetResponse calculate(String userId, LocalDate periodStart, LocalDate periodEnd) {
        LocalDate today = LocalDate.now(java.time.ZoneOffset.UTC);
        LocalDate start = periodStart == null ? today : periodStart;
        LocalDate end = periodEnd == null ? start.plusDays(defaultPeriodDays - 1L) : periodEnd;
        if (end.isBefore(start)) end = start;

        BigDecimal personalBalance = salaryRepository.findFirstByUserIdOrderByCalculatedAtDesc(userId)
            .map(calculation -> calculation.getResult())
            .orElse(BigDecimal.ZERO);

        List<Transaction> transactions = transactionRepository
            .findByUserIdAndTransactionDateBetween(userId, start, end);
        BigDecimal plannedExpenses = BigDecimal.ZERO;
        for (Transaction tx : transactions) {
            if (tx.getType() == TransactionType.EXPENSE
                && tx.getStatus() == TransactionStatus.PENDING
                && PERSONAL_CATEGORY.equalsIgnoreCase(tx.getCategoryName())) {
                plannedExpenses = plannedExpenses.add(tx.getAmount());
            }
        }

        int daysRemaining = (int) Math.max(1, ChronoUnit.DAYS.between(today, end) + 1);
        BigDecimal available = personalBalance.subtract(plannedExpenses).max(BigDecimal.ZERO);
        BigDecimal limit = available.divide(BigDecimal.valueOf(daysRemaining), 2, RoundingMode.DOWN);

        StringBuilder notes = new StringBuilder("Estimativa de planejamento, não garantia de saldo bancário. ");
        notes.append("Impostos e caixa do negócio não são dinheiro livre. ");
        if (personalBalance.compareTo(BigDecimal.ZERO) == 0) {
            notes.append("Calcule o salário virtual para obter um limite baseado em dados. ");
        }
        notes.append("Compromissos pessoais futuros reduzem o valor.");

        DailyBudget budget = new DailyBudget();
        budget.setUserId(userId);
        budget.setPeriodStart(start);
        budget.setPeriodEnd(end);
        budget.setPersonalBalance(personalBalance);
        budget.setPlannedExpenses(plannedExpenses);
        budget.setDaysRemaining(daysRemaining);
        budget.setLimit(limit);
        budget.setNotes(notes.toString());

        DailyBudget saved = repository.save(budget);
        auditService.log(userId, "DAILY_BUDGET_CALCULATED");
        return DailyBudgetResponse.from(saved);
    }
}
