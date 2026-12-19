package com.app.financeiro.mei.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record MeiDashboardResponse(
    int taxYear,
    String accumulated,
    String annualLimit,
    String percent,
    String projection,
    String source,
    String version,
    boolean limitConfigured,
    List<Alert> alerts,
    String note
) {
    public record Alert(int threshold, boolean reached) {
    }

    public static String dec(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }
}
