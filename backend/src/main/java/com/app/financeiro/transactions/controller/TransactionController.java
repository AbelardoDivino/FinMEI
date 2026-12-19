package com.app.financeiro.transactions.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.shared.api.PageResponse;
import com.app.financeiro.transactions.dto.TransactionRequest;
import com.app.financeiro.transactions.dto.TransactionResponse;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.service.TransactionService;
import com.app.financeiro.users.service.WorkspaceResolver;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final WorkspaceResolver workspaceResolver;

    public TransactionController(TransactionService transactionService, WorkspaceResolver workspaceResolver) {
        this.transactionService = transactionService;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<PageResponse<TransactionResponse>> list(
        @AuthenticationPrincipal String userId,
        @RequestParam(required = false) TransactionType type,
        @RequestParam(required = false) TransactionStatus status,
        @RequestParam(required = false) String categoryId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(transactionService.list(
            workspaceResolver.resolve(userId), type, status, categoryId, from, to, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<TransactionResponse> get(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        return ApiResponse.ok(transactionService.get(workspaceResolver.resolve(userId), id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TransactionResponse>> create(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody TransactionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
            transactionService.create(workspaceResolver.resolve(userId), request), "Movimentação registrada"));
    }

    @PutMapping("/{id}")
    public ApiResponse<TransactionResponse> update(
        @AuthenticationPrincipal String userId,
        @PathVariable String id,
        @Valid @RequestBody TransactionRequest request
    ) {
        return ApiResponse.ok(
            transactionService.update(workspaceResolver.resolve(userId), id, request), "Movimentação atualizada");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        transactionService.delete(workspaceResolver.resolve(userId), id);
        return ApiResponse.ok(null, "Movimentação excluída");
    }
}
