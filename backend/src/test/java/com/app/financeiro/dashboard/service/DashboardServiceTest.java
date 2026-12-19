package com.app.financeiro.dashboard.service;

import com.app.financeiro.dailybudget.repository.DailyBudgetRepository;
import com.app.financeiro.dashboard.dto.DashboardResponse;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private VirtualSalaryRepository salaryRepository;
    @Mock private DailyBudgetRepository dailyBudgetRepository;

    @Test
    void pendenteNaoEntraNasEntradasRecebidas() {
        when(transactionRepository.findByUserId("u1")).thenReturn(List.of(
            tx(TransactionType.INCOME, TransactionStatus.RECEIVED, "1200.00"),
            tx(TransactionType.INCOME, TransactionStatus.PENDING, "500.00"),
            tx(TransactionType.INCOME, TransactionStatus.TO_RECEIVE, "450.00"),
            tx(TransactionType.EXPENSE, TransactionStatus.PAID, "90.00"),
            tx(TransactionType.EXPENSE, TransactionStatus.PENDING, "70.00")
        ));

        DashboardResponse result = new DashboardService(transactionRepository, salaryRepository, dailyBudgetRepository).summary("u1");

        assertEquals("1200.00", result.income());
        assertEquals("90.00", result.expense());
        assertEquals(5, result.transactionCount());
    }

    @Test
    void indicadoresSemRegraSaoMarcadosComoIndisponiveis() {
        when(transactionRepository.findByUserId("u1")).thenReturn(List.of());

        DashboardResponse result = new DashboardService(transactionRepository, salaryRepository, dailyBudgetRepository).summary("u1");

        assertEquals("0.00", result.income());
        assertFalse(result.salary().available());
        assertNull(result.salary().value());
        assertFalse(result.dailyBudget().available());
        assertFalse(result.taxReserve().available());
    }

    private Transaction tx(TransactionType type, TransactionStatus status, String amount) {
        return new Transaction("u1", type, "Teste", new BigDecimal(amount), "cat1", "Serviços",
            status, LocalDate.of(2026, 12, 18), null, null);
    }
}
