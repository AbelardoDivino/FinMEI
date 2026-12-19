package com.app.financeiro.mei.service;

import com.app.financeiro.mei.dto.MeiDashboardResponse;
import com.app.financeiro.mei.model.MeiProfile;
import com.app.financeiro.mei.repository.MeiProfileRepository;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeiServiceTest {

    @Mock private MeiProfileRepository profileRepository;
    @Mock private TransactionRepository transactionRepository;

    @Test
    void limiteVemDeConfiguracaoEAlertasRespeitamExercicio() {
        int year = java.time.Year.now(java.time.ZoneOffset.UTC).getValue();
        MeiProfile profile = new MeiProfile("ws", year, new BigDecimal("81000.00"), "config", "1.0");
        when(profileRepository.findByWorkspaceIdAndTaxYear("ws", year)).thenReturn(Optional.of(profile));
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of(new Transaction("ws", TransactionType.INCOME, "Serviço",
                new BigDecimal("1000.00"), "cat", "Serviços", TransactionStatus.RECEIVED,
                LocalDate.now(), null, null)));

        MeiService service = new MeiService(profileRepository, transactionRepository,
            "81000.00", "70,90,100");
        MeiDashboardResponse result = service.dashboard("ws");

        assertEquals("1000.00", result.accumulated());
        assertEquals("81000.00", result.annualLimit());
        assertTrue(result.limitConfigured());
        assertEquals(3, result.alerts().size());
        assertTrue(result.alerts().stream().noneMatch(MeiDashboardResponse.Alert::reached));
        assertTrue(result.note().contains("declara"));
    }

    @Test
    void semLimiteConfiguradoProjecaoFicaIndisponivel() {
        int year = java.time.Year.now(java.time.ZoneOffset.UTC).getValue();
        MeiProfile profile = new MeiProfile("ws", year, null, "sem-regra", "sem-regra");
        when(profileRepository.findByWorkspaceIdAndTaxYear("ws", year)).thenReturn(Optional.of(profile));
        when(transactionRepository.findByUserIdAndTransactionDateBetween(any(), any(), any()))
            .thenReturn(List.of());

        MeiService service = new MeiService(profileRepository, transactionRepository, "", "70,90,100");
        MeiDashboardResponse result = service.dashboard("ws");

        assertFalse(result.limitConfigured());
        assertNull(result.projection());
        assertNull(result.annualLimit());
    }
}
