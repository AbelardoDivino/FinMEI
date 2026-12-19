package com.app.financeiro.clients.service;

import com.app.financeiro.clients.dto.ClientRequest;
import com.app.financeiro.clients.dto.ClientResponse;
import com.app.financeiro.clients.model.Client;
import com.app.financeiro.clients.repository.ClientRepository;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class ClientService {

    private final ClientRepository repository;
    private final AuditService auditService;

    public ClientService(ClientRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    public List<ClientResponse> list(String workspaceId) {
        return repository.findByWorkspaceIdOrderByNameAsc(workspaceId).stream()
            .map(ClientResponse::from).toList();
    }

    public ClientResponse create(String workspaceId, ClientRequest request) {
        Client saved = repository.save(new Client(
            workspaceId, request.name().trim(),
            blankToNull(request.document()), blankToNull(request.email()), blankToNull(request.phone())));
        auditService.log(workspaceId, "CLIENT_CREATED");
        return ClientResponse.from(saved);
    }

    public ClientResponse update(String workspaceId, String id, ClientRequest request) {
        Client client = owned(workspaceId, id);
        client.setName(request.name().trim());
        client.setDocument(blankToNull(request.document()));
        client.setEmail(blankToNull(request.email()));
        client.setPhone(blankToNull(request.phone()));
        client.setUpdatedAt(Instant.now());
        Client saved = repository.save(client);
        auditService.log(workspaceId, "CLIENT_UPDATED");
        return ClientResponse.from(saved);
    }

    public void delete(String workspaceId, String id) {
        owned(workspaceId, id);
        repository.deleteByIdAndWorkspaceId(id, workspaceId);
        auditService.log(workspaceId, "CLIENT_DELETED");
    }

    public Client owned(String workspaceId, String id) {
        return repository.findByIdAndWorkspaceId(id, workspaceId)
            .orElseThrow(() -> new DomainException("CLIENT_NOT_FOUND", "Cliente não encontrado"));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
