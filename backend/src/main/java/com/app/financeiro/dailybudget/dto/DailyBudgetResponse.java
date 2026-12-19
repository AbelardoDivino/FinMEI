package com.app.financeiro.dailybudget.dto;

import com.app.financeiro.dailybudget.model.DailyBudget;

import java.math.RoundingMode;

public record DailyBudgetResponse(
    String periodStart,
    String periodEnd,
    String personalBalance,
    String plannedExpenses,
    int daysRemaining,
    String limit,
    String notes,
    String calculatedAt
) {
    private static String dec(java.math.BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    public static DailyBudgetResponse from(DailyBudget budget) {
        return new DailyBudgetResponse(
            budget.getPeriodStart().toString(), budget.getPeriodEnd().toString(),
            dec(budget.getPersonalBalance()), dec(budget.getPlannedExpenses()),
            budget.getDaysRemaining(), dec(budget.getLimit()), budget.getNotes(),
            budget.getCalculatedAt() == null ? null : budget.getCalculatedAt().toString()
        );
    }
}
