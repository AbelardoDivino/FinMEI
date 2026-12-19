package com.app.financeiro.dashboard.controller;

import com.app.financeiro.dashboard.dto.DashboardResponse;
import com.app.financeiro.dashboard.service.DashboardService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final WorkspaceResolver workspaceResolver;

    public DashboardController(DashboardService dashboardService, WorkspaceResolver workspaceResolver) {
        this.dashboardService = dashboardService;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<DashboardResponse> summary(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(dashboardService.summary(workspaceResolver.resolve(userId)));
    }
}
