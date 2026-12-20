package com.app.financeiro.users.repository;

import com.app.financeiro.users.model.Consent;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ConsentRepository extends MongoRepository<Consent, String> {
    List<Consent> findByUserId(String userId);
    Optional<Consent> findByUserIdAndKey(String userId, String key);
}
