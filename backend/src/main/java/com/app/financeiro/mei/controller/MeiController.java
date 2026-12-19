package com.app.financeiro.mei.controller;

import com.app.financeiro.mei.dto.MeiDashboardResponse;
import com.app.financeiro.mei.service.MeiService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mei")
public class MeiController {

    private final MeiService meiService;
    private final WorkspaceResolver workspaceResolver;

    public MeiController(MeiService meiService, WorkspaceResolver workspaceResolver) {
        this.meiService = meiService;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping("/dashboard")
    public ApiResponse<MeiDashboardResponse> dashboard(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(meiService.dashboard(workspaceResolver.resolve(userId)));
    }

    @GetMapping("/revenue")
    public ApiResponse<List<MeiService.MonthlyRevenue>> revenue(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(meiService.revenue(workspaceResolver.resolve(userId)));
    }

    @GetMapping("/projection")
    public ApiResponse<String> projection(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(meiService.projection(workspaceResolver.resolve(userId)));
    }
}
