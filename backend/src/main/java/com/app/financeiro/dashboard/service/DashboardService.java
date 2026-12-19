package com.app.financeiro.dashboard.service;

import com.app.financeiro.dailybudget.repository.DailyBudgetRepository;
import com.app.financeiro.dashboard.dto.DashboardResponse;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

/** Resumo derivado somente de movimentações efetivamente recebidas/pagas. */
@Service
public class DashboardService {

    private final TransactionRepository transactionRepository;
    private final VirtualSalaryRepository salaryRepository;
    private final DailyBudgetRepository dailyBudgetRepository;

    public DashboardService(
        TransactionRepository transactionRepository,
        VirtualSalaryRepository salaryRepository,
        DailyBudgetRepository dailyBudgetRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.salaryRepository = salaryRepository;
        this.dailyBudgetRepository = dailyBudgetRepository;
    }

    public DashboardResponse summary(String userId) {
        List<Transaction> transactions = transactionRepository.findByUserId(userId);

        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction tx : transactions) {
            if (!isCounted(tx.getStatus())) continue;
            if (tx.getType() == TransactionType.INCOME) income = income.add(tx.getAmount());
            else expense = expense.add(tx.getAmount());
        }

        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        String period = new java.time.format.DateTimeFormatterBuilder()
            .appendPattern("MMMM/uuuu")
            .toFormatter(java.util.Locale.forLanguageTag("pt-BR"))
            .withZone(ZoneOffset.UTC)
            .format(current.atDay(1).atStartOfDay(ZoneOffset.UTC));

        var salary = salaryRepository.findFirstByUserIdOrderByCalculatedAtDesc(userId);
        var budget = dailyBudgetRepository.findFirstByUserIdOrderByCalculatedAtDesc(userId);

        DashboardResponse.Indicator salaryIndicator = salary.isPresent()
            ? new DashboardResponse.Indicator(true, DashboardResponse.decimal(salary.get().getResult()),
                "Estimativa versionada " + salary.get().getFormulaVersion() + " — não é saldo bancário.")
            : new DashboardResponse.Indicator(false, null,
                "Calcule o salário virtual para ver a estimativa.");

        DashboardResponse.Indicator budgetIndicator = budget.isPresent()
            ? new DashboardResponse.Indicator(true, DashboardResponse.decimal(budget.get().getLimit()),
                "Período " + budget.get().getPeriodStart() + " a " + budget.get().getPeriodEnd()
                    + " · " + budget.get().getDaysRemaining() + " dias restantes.")
            : new DashboardResponse.Indicator(false, null,
                "Calcule o salário virtual para obter o limite diário.");

        return new DashboardResponse(
            period,
            DashboardResponse.decimal(income),
            DashboardResponse.decimal(expense),
            transactions.size(),
            salaryIndicator,
            budgetIndicator,
            new DashboardResponse.Indicator(false, null,
                "Regras tributárias pendentes de validação por contador e fontes oficiais."),
            Instant.now().toString()
        );
    }

    private boolean isCounted(TransactionStatus status) {
        return status != null && status.isCounted();
    }
}
