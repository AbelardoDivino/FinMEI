package com.app.financeiro.mei.repository;

import com.app.financeiro.mei.model.MeiProfile;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface MeiProfileRepository extends MongoRepository<MeiProfile, String> {
    Optional<MeiProfile> findByWorkspaceIdAndTaxYear(String workspaceId, int taxYear);
}
