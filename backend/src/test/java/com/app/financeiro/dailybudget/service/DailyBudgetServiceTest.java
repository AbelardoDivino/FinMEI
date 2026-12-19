package com.app.financeiro.dailybudget.service;

import com.app.financeiro.dailybudget.dto.DailyBudgetResponse;
import com.app.financeiro.dailybudget.model.DailyBudget;
import com.app.financeiro.dailybudget.repository.DailyBudgetRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.virtualsalary.model.VirtualSalaryCalculation;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class DailyBudgetServiceTest {

    @Mock private DailyBudgetRepository repository;
    @Mock private VirtualSalaryRepository salaryRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AuditService auditService;

    private DailyBudgetService service;

    @BeforeEach
    void setUp() {
        service = new DailyBudgetService(
            repository, salaryRepository, transactionRepository, auditService, 10);
    }

    private VirtualSalaryCalculation salary(String result) {
        VirtualSalaryCalculation calculation = new VirtualSalaryCalculation();
        calculation.setResult(new BigDecimal(result));
        calculation.setFormulaVersion("1.0-illustrative");
        return calculation;
    }

    @Test
    void compromissoPessoalReduzOLimiteDiario() {
        LocalDate start = LocalDate.now(java.time.ZoneOffset.UTC);
        when(salaryRepository.findFirstByUserIdOrderByCalculatedAtDesc("u1"))
            .thenReturn(Optional.of(salary("1000.00")));
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of(new Transaction("u1", TransactionType.EXPENSE, "Viagem",
                new BigDecimal("200.00"), "cat", "Uso pessoal", TransactionStatus.PENDING,
                start, null, null)));
        when(repository.save(any(DailyBudget.class))).thenAnswer(inv -> inv.getArgument(0));

        DailyBudgetResponse result = service.calculate("u1", start, start.plusDays(9));

        assertEquals("200.00", result.plannedExpenses());
        assertEquals("80.00", result.limit(), "800 / 10 dias");
    }

    @Test
    void semSalarioCalculadoLimiteEZeroComExplicacao() {
        LocalDate start = LocalDate.now(java.time.ZoneOffset.UTC);
        when(salaryRepository.findFirstByUserIdOrderByCalculatedAtDesc("u1")).thenReturn(Optional.empty());
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of());
        when(repository.save(any(DailyBudget.class))).thenAnswer(inv -> inv.getArgument(0));

        DailyBudgetResponse result = service.calculate("u1", start, start);

        assertEquals("0.00", result.limit());
        assertTrue(result.notes().contains("salário virtual"));
    }
}
