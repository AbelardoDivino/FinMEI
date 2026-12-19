package com.app.financeiro.receivables.repository;

import com.app.financeiro.receivables.model.Receivable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ReceivableRepository extends MongoRepository<Receivable, String> {
    List<Receivable> findByWorkspaceIdOrderByDueDateAsc(String workspaceId);
    Optional<Receivable> findByIdAndWorkspaceId(String id, String workspaceId);
    long deleteByIdAndWorkspaceId(String id, String workspaceId);
}
