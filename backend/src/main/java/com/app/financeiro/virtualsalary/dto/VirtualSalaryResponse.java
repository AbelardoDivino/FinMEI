package com.app.financeiro.virtualsalary.dto;

import com.app.financeiro.virtualsalary.model.VirtualSalaryCalculation;

import java.math.RoundingMode;
import java.util.Map;

public record VirtualSalaryResponse(
    String id,
    String formulaVersion,
    String periodStart,
    String periodEnd,
    String averageIncome,
    String operationalExpenses,
    String estimatedTaxes,
    String safetyReserve,
    String availableCash,
    String result,
    int monthsConsidered,
    boolean lowHistory,
    Map<String, String> inputs,
    String notes,
    String calculatedAt
) {
    private static String dec(java.math.BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    public static VirtualSalaryResponse from(VirtualSalaryCalculation calculation) {
        return new VirtualSalaryResponse(
            calculation.getId(), calculation.getFormulaVersion(),
            calculation.getPeriodStart().toString(), calculation.getPeriodEnd().toString(),
            dec(calculation.getAverageIncome()), dec(calculation.getOperationalExpenses()),
            dec(calculation.getEstimatedTaxes()), dec(calculation.getSafetyReserve()),
            dec(calculation.getAvailableCash()), dec(calculation.getResult()),
            calculation.getMonthsConsidered(), calculation.isLowHistory(),
            calculation.getInputs(), calculation.getNotes(),
            calculation.getCalculatedAt() == null ? null : calculation.getCalculatedAt().toString()
        );
    }
}
