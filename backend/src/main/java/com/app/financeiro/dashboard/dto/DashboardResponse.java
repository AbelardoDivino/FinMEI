package com.app.financeiro.dashboard.dto;

import java.math.RoundingMode;

/** Indicadores indisponíveis têm available=false e value=null — nunca inventamos números. */
public record DashboardResponse(
    String periodLabel,
    String income,
    String expense,
    int transactionCount,
    Indicator salary,
    Indicator dailyBudget,
    Indicator taxReserve,
    String calculatedAt
) {
    public record Indicator(boolean available, String value, String note) {
    }

    public static String decimal(java.math.BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }
}
