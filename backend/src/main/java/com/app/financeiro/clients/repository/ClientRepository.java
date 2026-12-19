package com.app.financeiro.clients.repository;

import com.app.financeiro.clients.model.Client;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends MongoRepository<Client, String> {
    List<Client> findByWorkspaceIdOrderByNameAsc(String workspaceId);
    Optional<Client> findByIdAndWorkspaceId(String id, String workspaceId);
    long deleteByIdAndWorkspaceId(String id, String workspaceId);
}
