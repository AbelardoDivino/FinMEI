package com.app.financeiro.attachments.repository;

import com.app.financeiro.attachments.model.Attachment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AttachmentRepository extends MongoRepository<Attachment, String> {
    List<Attachment> findByTransactionIdAndWorkspaceId(String transactionId, String workspaceId);
    Optional<Attachment> findByIdAndWorkspaceId(String id, String workspaceId);
}
