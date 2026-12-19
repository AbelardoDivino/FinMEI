package com.app.financeiro.clients.controller;

import com.app.financeiro.clients.dto.ClientRequest;
import com.app.financeiro.clients.dto.ClientResponse;
import com.app.financeiro.clients.service.ClientService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    private final ClientService service;
    private final WorkspaceResolver workspaceResolver;

    public ClientController(ClientService service, WorkspaceResolver workspaceResolver) {
        this.service = service;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<List<ClientResponse>> list(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.list(workspaceResolver.resolve(userId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ClientResponse>> create(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody ClientRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(service.create(workspaceResolver.resolve(userId), request), "Cliente cadastrado"));
    }

    @PutMapping("/{id}")
    public ApiResponse<ClientResponse> update(
        @AuthenticationPrincipal String userId,
        @PathVariable String id,
        @Valid @RequestBody ClientRequest request
    ) {
        return ApiResponse.ok(service.update(workspaceResolver.resolve(userId), id, request), "Cliente atualizado");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        service.delete(workspaceResolver.resolve(userId), id);
        return ApiResponse.ok(null, "Cliente excluído");
    }
}
