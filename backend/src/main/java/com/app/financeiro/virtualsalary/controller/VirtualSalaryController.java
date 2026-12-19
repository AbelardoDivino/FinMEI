package com.app.financeiro.virtualsalary.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.shared.api.PageResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import com.app.financeiro.virtualsalary.dto.VirtualSalaryResponse;
import com.app.financeiro.virtualsalary.service.VirtualSalaryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/virtual-salary")
public class VirtualSalaryController {

    private final VirtualSalaryService service;
    private final WorkspaceResolver workspaceResolver;

    public VirtualSalaryController(VirtualSalaryService service, WorkspaceResolver workspaceResolver) {
        this.service = service;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<VirtualSalaryResponse> latest(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.latest(workspaceResolver.resolve(userId)).orElse(null));
    }

    @PostMapping("/calculate")
    public ApiResponse<VirtualSalaryResponse> calculate(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.calculate(workspaceResolver.resolve(userId)), "Salário virtual calculado");
    }

    @GetMapping("/history")
    public ApiResponse<PageResponse<VirtualSalaryResponse>> history(
        @AuthenticationPrincipal String userId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(service.history(workspaceResolver.resolve(userId), page, size));
    }
}
