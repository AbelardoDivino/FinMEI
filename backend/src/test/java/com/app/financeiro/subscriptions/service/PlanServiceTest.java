package com.app.financeiro.subscriptions.service;

import com.app.financeiro.subscriptions.dto.PlanResponse;
import com.app.financeiro.subscriptions.model.Plan;
import com.app.financeiro.subscriptions.repository.PlanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest {

    @Mock private PlanRepository repository;

    @Test
    void catalogoContemApenasOsDoisPlanosPagosComPrecosDefinidos() {
        when(repository.count()).thenReturn(0L);
        when(repository.save(any(Plan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.findAll()).thenAnswer(inv -> List.of(
            new Plan("PREMIUM_MONTHLY", "Premium", new BigDecimal("29.90"), "MONTHLY", List.of(), 1),
            new Plan("PREMIUM_PLUS_MONTHLY", "Premium Plus", new BigDecimal("40.99"),
                "MONTHLY", List.of("Até 10 contas para operar em equipe"), 10)
        ));

        List<PlanResponse> plans = new PlanService(repository).list();

        ArgumentCaptor<Plan> saved = ArgumentCaptor.forClass(Plan.class);
        verify(repository, times(2)).save(saved.capture());
        assertEquals(2, plans.size());
        assertEquals("PREMIUM_MONTHLY", plans.get(0).code());
        assertEquals("29.90", plans.get(0).amount());
        assertEquals("40.99", plans.get(1).amount());
        assertEquals(10, plans.get(1).teamAccountLimit());
        assertTrue(plans.stream().noneMatch(p -> p.code().equals("FREE")));
    }

    @Test
    void limiteDeContasDoPremiumPlusE10() {
        when(repository.count()).thenReturn(1L);
        when(repository.findByCodeAndActiveTrue("PREMIUM_PLUS_MONTHLY")).thenReturn(Optional.of(
            new Plan("PREMIUM_PLUS_MONTHLY", "Premium Plus", new BigDecimal("40.99"),
                "MONTHLY", List.of(), 10)));

        assertEquals(10, new PlanService(repository).teamAccountLimit("PREMIUM_PLUS_MONTHLY"));
    }
}
