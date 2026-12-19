package com.app.financeiro.receivables.controller;

import com.app.financeiro.receivables.dto.ReceivableRequest;
import com.app.financeiro.receivables.dto.ReceivableResponse;
import com.app.financeiro.receivables.service.ReceivableService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/receivables")
public class ReceivableController {

    private final ReceivableService service;
    private final WorkspaceResolver workspaceResolver;

    public ReceivableController(ReceivableService service, WorkspaceResolver workspaceResolver) {
        this.service = service;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<List<ReceivableResponse>> list(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.list(workspaceResolver.resolve(userId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReceivableResponse>> create(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody ReceivableRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(service.create(workspaceResolver.resolve(userId), request), "Cobrança criada"));
    }

    @PostMapping("/{id}/mark-received")
    public ApiResponse<ReceivableResponse> markReceived(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        String workspaceId = workspaceResolver.resolve(userId);
        return ApiResponse.ok(service.markReceived(workspaceId, userId, id), "Cobrança marcada como recebida");
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<ReceivableResponse> cancel(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        String workspaceId = workspaceResolver.resolve(userId);
        return ApiResponse.ok(service.cancel(workspaceId, userId, id), "Cobrança cancelada");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        service.delete(workspaceResolver.resolve(userId), id);
        return ApiResponse.ok(null, "Cobrança excluída");
    }
}
