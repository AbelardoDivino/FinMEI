package com.app.financeiro.subscriptions.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.subscriptions.dto.PlanResponse;
import com.app.financeiro.subscriptions.service.PlanService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/plans")
public class PlanController {

    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public ApiResponse<List<PlanResponse>> list() {
        return ApiResponse.ok(planService.list());
    }
}
