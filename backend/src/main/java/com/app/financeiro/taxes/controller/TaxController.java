package com.app.financeiro.taxes.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.taxes.dto.TaxMutationRequest;
import com.app.financeiro.taxes.dto.TaxSummaryResponse;
import com.app.financeiro.taxes.model.TaxRule;
import com.app.financeiro.taxes.service.TaxService;
import com.app.financeiro.users.service.WorkspaceResolver;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/taxes")
public class TaxController {

    private final TaxService taxService;
    private final WorkspaceResolver workspaceResolver;

    public TaxController(TaxService taxService, WorkspaceResolver workspaceResolver) {
        this.taxService = taxService;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<TaxSummaryResponse> summary(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(taxService.summary(workspaceResolver.resolve(userId)));
    }

    @PostMapping("/reservations")
    public ApiResponse<Void> reserve(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody TaxMutationRequest request
    ) {
        taxService.reserve(workspaceResolver.resolve(userId), request);
        return ApiResponse.ok(null, "Reserva registrada");
    }

    @PostMapping("/payments")
    public ApiResponse<Void> pay(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody TaxMutationRequest request
    ) {
        taxService.pay(workspaceResolver.resolve(userId), request);
        return ApiResponse.ok(null, "Pagamento registrado");
    }

    @GetMapping("/rules")
    public ApiResponse<List<TaxRule>> rules() {
        return ApiResponse.ok(taxService.rules());
    }
}
