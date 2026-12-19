package com.app.financeiro.dailybudget.controller;

import com.app.financeiro.dailybudget.dto.DailyBudgetResponse;
import com.app.financeiro.dailybudget.service.DailyBudgetService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/daily-budget")
public class DailyBudgetController {

    private final DailyBudgetService service;
    private final WorkspaceResolver workspaceResolver;

    public DailyBudgetController(DailyBudgetService service, WorkspaceResolver workspaceResolver) {
        this.service = service;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<DailyBudgetResponse> current(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.current(workspaceResolver.resolve(userId)));
    }

    @PutMapping("/config")
    public ApiResponse<DailyBudgetResponse> configure(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody ConfigRequest request
    ) {
        return ApiResponse.ok(
            service.calculate(workspaceResolver.resolve(userId), request.periodStart(), request.periodEnd()),
            "Limite diário recalculado");
    }

    public record ConfigRequest(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd
    ) {
    }
}
