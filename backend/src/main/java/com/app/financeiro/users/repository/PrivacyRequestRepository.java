package com.app.financeiro.users.repository;

import com.app.financeiro.users.model.PrivacyRequest;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PrivacyRequestRepository extends MongoRepository<PrivacyRequest, String> {
    List<PrivacyRequest> findByUserIdOrderByCreatedAtDesc(String userId);
}
