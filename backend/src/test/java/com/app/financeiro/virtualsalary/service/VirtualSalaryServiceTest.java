package com.app.financeiro.virtualsalary.service;

import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import com.app.financeiro.virtualsalary.dto.VirtualSalaryResponse;
import com.app.financeiro.virtualsalary.model.VirtualSalaryCalculation;
import com.app.financeiro.virtualsalary.repository.VirtualSalaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VirtualSalaryServiceTest {

    @Mock private VirtualSalaryRepository repository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AuditService auditService;

    private VirtualSalaryService service;

    @BeforeEach
    void setUp() {
        service = new VirtualSalaryService(
            repository, transactionRepository, auditService,
            "1.0-illustrative", 6, 3, new BigDecimal("0.10"), BigDecimal.ZERO);
    }

    private Transaction tx(TransactionType type, TransactionStatus status, String amount, LocalDate date) {
        return new Transaction("u1", type, "Teste", new BigDecimal(amount), "cat", "Serviços",
            status, date, null, null);
    }

    @Test
    void pendenteNaoEntraEResultadoNaoUltrapassaCaixa() {
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of(
                tx(TransactionType.INCOME, TransactionStatus.RECEIVED, "1200.00", LocalDate.now()),
                tx(TransactionType.INCOME, TransactionStatus.TO_RECEIVE, "900.00", LocalDate.now()),
                tx(TransactionType.EXPENSE, TransactionStatus.PAID, "1200.00", LocalDate.now())
            ));
        when(repository.save(any(VirtualSalaryCalculation.class))).thenAnswer(inv -> inv.getArgument(0));

        VirtualSalaryResponse result = service.calculate("u1");

        assertEquals("0.00", result.availableCash());
        assertEquals("0.00", result.result(), "retirada nunca acima do caixa disponível");
        assertEquals("1200.00", result.inputs().get("receivedIncome"));
    }

    @Test
    void historicoCurtoEMarcadoENaoInventaMeses() {
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of(
                tx(TransactionType.INCOME, TransactionStatus.RECEIVED, "3000.00", LocalDate.now())
            ));
        when(repository.save(any(VirtualSalaryCalculation.class))).thenAnswer(inv -> inv.getArgument(0));

        VirtualSalaryResponse result = service.calculate("u1");

        assertTrue(result.lowHistory());
        assertEquals("6", result.inputs().get("monthsConsidered"));
        assertEquals("1", result.inputs().get("monthsWithIncome"));
        assertEquals("1.0-illustrative", result.formulaVersion());
    }

    @Test
    void snapshotEAuditavelEReproduzivel() {
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of(
                tx(TransactionType.INCOME, TransactionStatus.RECEIVED, "3500.00", LocalDate.now()),
                tx(TransactionType.EXPENSE, TransactionStatus.PAID, "500.00", LocalDate.now())
            ));
        when(repository.save(any(VirtualSalaryCalculation.class))).thenAnswer(inv -> inv.getArgument(0));

        VirtualSalaryResponse first = service.calculate("u1");
        VirtualSalaryResponse second = service.calculate("u1");

        assertEquals(first.result(), second.result());
        assertEquals(first.averageIncome(), second.averageIncome());
        assertEquals(first.safetyReserve(), second.safetyReserve());
        assertEquals(first.formulaVersion(), second.formulaVersion());
        ArgumentCaptor<VirtualSalaryCalculation> captor = ArgumentCaptor.forClass(VirtualSalaryCalculation.class);
        verify(repository, times(2)).save(captor.capture());
        assertEquals("u1", captor.getAllValues().get(0).getUserId());
        verify(auditService, times(2)).log("u1", "VIRTUAL_SALARY_CALCULATED");
    }
}
