package com.app.financeiro.taxes.service;

import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.taxes.dto.TaxMutationRequest;
import com.app.financeiro.taxes.dto.TaxSummaryResponse;
import com.app.financeiro.taxes.model.TaxReservation;
import com.app.financeiro.taxes.repository.TaxReservationRepository;
import com.app.financeiro.taxes.repository.TaxRuleRepository;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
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
class TaxServiceTest {

    @Mock private TaxRuleRepository ruleRepository;
    @Mock private TaxReservationRepository reservationRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AuditService auditService;

    private TaxService service;

    @BeforeEach
    void setUp() {
        service = new TaxService(ruleRepository, reservationRepository,
            transactionRepository, auditService, "");
    }

    private Transaction tx(TransactionType type, TransactionStatus status, String amount) {
        return new Transaction("ws", type, "Teste", new BigDecimal(amount), "cat", "Serviços",
            status, LocalDate.now(), null, null);
    }

    @Test
    void estimativaNaoInventaImpostoComRegraNaoValidada() {
        com.app.financeiro.taxes.model.TaxRule rule =
            new com.app.financeiro.taxes.model.TaxRule(
                "ILLUSTRATIVE", "Ilustrativa", BigDecimal.ZERO,
                "não validada", "1.0-illustrative", LocalDate.of(2020, 1, 1));
        when(ruleRepository.findByActiveTrue()).thenReturn(List.of(rule));
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of(tx(TransactionType.INCOME, TransactionStatus.RECEIVED, "1000.00")));
        when(reservationRepository.findByWorkspaceIdAndCompetence(any(), any()))
            .thenReturn(Optional.empty());
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TaxSummaryResponse result = service.summary("ws");

        assertEquals("0.00", result.estimatedAmount());
        assertFalse(result.ruleValidated());
        assertTrue(result.note().contains("substitui contador"));
    }

    @Test
    void reservaEPagamentoAcumulamPorCompetencia() {
        TaxReservation reservation = new TaxReservation("ws", "2026-12");
        when(reservationRepository.findByWorkspaceIdAndCompetence("ws", "2026-12"))
            .thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.reserve("ws", new TaxMutationRequest("2026-12", new BigDecimal("50.00"), null, null));
        service.pay("ws", new TaxMutationRequest("2026-12", new BigDecimal("20.00"), null, null));

        assertEquals(new BigDecimal("50.00"), reservation.getReservedAmount());
        assertEquals(new BigDecimal("20.00"), reservation.getPaidAmount());
        verify(auditService).log("ws", "TAX_RESERVATION_RECORDED");
        verify(auditService).log("ws", "TAX_PAYMENT_RECORDED");
    }
}
