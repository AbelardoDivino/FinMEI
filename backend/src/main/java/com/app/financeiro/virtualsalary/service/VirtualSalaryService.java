package com.app.financeiro.virtualsalary.service;

import com.app.financeiro.shared.api.PageResponse;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.virtualsalary.dto.VirtualSalaryResponse;
import com.app.financeiro.virtualsalary.model.VirtualSalaryCalculation;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cálculo versionado e reproduzível. Nenhuma regra tributária é inventada: a estimativa de impostos
 * vem de configuração explicitamente marcada como não validada (default 0).
 */
@Service
public class VirtualSalaryService {

    private final VirtualSalaryRepository repository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;

    private final String formulaVersion;
    private final int historyMonths;
    private final int minHistoryMonths;
    private final BigDecimal safetyReservePercent;
    private final BigDecimal estimatedTaxAmount;

    public VirtualSalaryService(
        VirtualSalaryRepository repository,
        TransactionRepository transactionRepository,
        AuditService auditService,
        @Value("${finance.salary.formula-version}") String formulaVersion,
        @Value("${finance.salary.history-months}") int historyMonths,
        @Value("${finance.salary.min-history-months}") int minHistoryMonths,
        @Value("${finance.salary.safety-reserve-percent}") BigDecimal safetyReservePercent,
        @Value("${finance.salary.estimated-tax-amount}") BigDecimal estimatedTaxAmount
    ) {
        this.repository = repository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.formulaVersion = formulaVersion;
        this.historyMonths = Math.max(1, historyMonths);
        this.minHistoryMonths = Math.max(1, minHistoryMonths);
        this.safetyReservePercent = safetyReservePercent;
        this.estimatedTaxAmount = estimatedTaxAmount;
    }

    /** Retorna vazio quando nunca houve cálculo (200 com data null, sem 400 no console). */
    public Optional<VirtualSalaryResponse> latest(String userId) {
        return repository.findFirstByUserIdOrderByCalculatedAtDesc(userId)
            .map(VirtualSalaryResponse::from);
    }

    public PageResponse<VirtualSalaryResponse> history(String userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        var pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "calculatedAt"));
        long total = repository.count();
        var items = repository.findByUserIdOrderByCalculatedAtDesc(userId, pageable).stream()
            .map(VirtualSalaryResponse::from)
            .toList();
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public VirtualSalaryResponse calculate(String userId) {
        LocalDate today = LocalDate.now(java.time.ZoneOffset.UTC);
        LocalDate periodStart = today.minusMonths(historyMonths).withDayOfMonth(1);
        LocalDate periodEnd = today;

        List<Transaction> transactions = transactionRepository
            .findByUserIdAndTransactionDateBetween(userId, periodStart, periodEnd);

        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal operationalExpenses = BigDecimal.ZERO;
        Set<YearMonth> monthsWithIncome = new java.util.HashSet<>();

        for (Transaction tx : transactions) {
            if (tx.getType() == TransactionType.INCOME && tx.getStatus() == TransactionStatus.RECEIVED) {
                totalIncome = totalIncome.add(tx.getAmount());
                monthsWithIncome.add(YearMonth.from(tx.getTransactionDate()));
            } else if (tx.getType() == TransactionType.EXPENSE && tx.getStatus() == TransactionStatus.PAID) {
                operationalExpenses = operationalExpenses.add(tx.getAmount());
            }
        }

        BigDecimal averageIncome = totalIncome.divide(BigDecimal.valueOf(historyMonths), 2, RoundingMode.DOWN);
        BigDecimal safetyReserve = averageIncome.multiply(safetyReservePercent).setScale(2, RoundingMode.DOWN);
        BigDecimal estimatedTaxes = estimatedTaxAmount.setScale(2, RoundingMode.DOWN);
        BigDecimal availableCash = totalIncome.subtract(operationalExpenses).max(BigDecimal.ZERO);

        BigDecimal uncapped = averageIncome
            .subtract(operationalExpenses)
            .subtract(safetyReserve)
            .subtract(estimatedTaxes)
            .max(BigDecimal.ZERO);
        // Nunca indicar retirada acima do caixa efetivamente disponível no período.
        BigDecimal result = uncapped.min(availableCash).setScale(2, RoundingMode.DOWN);

        boolean lowHistory = monthsWithIncome.size() < minHistoryMonths;

        Map<String, String> inputs = new LinkedHashMap<>();
        inputs.put("receivedIncome", totalIncome.toPlainString());
        inputs.put("paidOperationalExpenses", operationalExpenses.toPlainString());
        inputs.put("monthsConsidered", String.valueOf(historyMonths));
        inputs.put("monthsWithIncome", String.valueOf(monthsWithIncome.size()));
        inputs.put("safetyReservePercent", safetyReservePercent.toPlainString());
        inputs.put("estimatedTaxAmount", estimatedTaxes.toPlainString());
        inputs.put("estimatedTaxSource", "configuração local não validada por contador");
        inputs.put("availableCashCap", availableCash.toPlainString());

        StringBuilder notes = new StringBuilder("Componentes: receitas recebidas médias menos despesas ");
        notes.append("operacionais pagas, impostos estimados e reserva de segurança. ");
        notes.append("O resultado é limitado ao caixa disponível. ");
        if (lowHistory) {
            notes.append("Histórico insuficiente: meses sem receita reduzem a média. ");
        }
        notes.append("Imposto estimado é configurável e não validado; não substitui contador.");

        VirtualSalaryCalculation calculation = new VirtualSalaryCalculation();
        calculation.setUserId(userId);
        calculation.setFormulaVersion(formulaVersion);
        calculation.setPeriodStart(periodStart);
        calculation.setPeriodEnd(periodEnd);
        calculation.setAverageIncome(averageIncome);
        calculation.setOperationalExpenses(operationalExpenses);
        calculation.setEstimatedTaxes(estimatedTaxes);
        calculation.setSafetyReserve(safetyReserve);
        calculation.setAvailableCash(availableCash);
        calculation.setResult(result);
        calculation.setMonthsConsidered(historyMonths);
        calculation.setLowHistory(lowHistory);
        calculation.setInputs(inputs);
        calculation.setNotes(notes.toString());

        VirtualSalaryCalculation saved = repository.save(calculation);
        auditService.log(userId, "VIRTUAL_SALARY_CALCULATED");
        return VirtualSalaryResponse.from(saved);
    }
}
