package com.app.financeiro.subscriptions.repository;

import com.app.financeiro.subscriptions.model.Plan;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PlanRepository extends MongoRepository<Plan, String> {
    Optional<Plan> findByCodeAndActiveTrue(String code);
}
