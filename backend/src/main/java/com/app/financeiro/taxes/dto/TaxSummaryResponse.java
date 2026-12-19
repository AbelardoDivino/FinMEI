package com.app.financeiro.taxes.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public record TaxSummaryResponse(
    String competence,
    String estimatedAmount,
    String reservedAmount,
    String paidAmount,
    String ruleCode,
    String ruleVersion,
    String ruleSource,
    String effectiveFrom,
    String effectiveTo,
    String dueDate,
    boolean ruleValidated,
    String note,
    List<Competence> history
) {
    public record Competence(
        String competence, String estimatedAmount, String reservedAmount, String paidAmount
    ) {
    }

    public static String dec(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }
}
