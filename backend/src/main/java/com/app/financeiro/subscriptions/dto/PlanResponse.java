package com.app.financeiro.subscriptions.dto;

import com.app.financeiro.subscriptions.model.Plan;

import java.math.RoundingMode;
import java.util.List;

public record PlanResponse(
    String code,
    String name,
    String amount,
    String currency,
    String interval,
    List<String> features,
    int teamAccountLimit
) {
    public static PlanResponse from(Plan plan) {
        return new PlanResponse(
            plan.getCode(), plan.getName(),
            plan.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
            plan.getCurrency(), plan.getInterval(), plan.getFeatures(), plan.getTeamAccountLimit()
        );
    }
}
