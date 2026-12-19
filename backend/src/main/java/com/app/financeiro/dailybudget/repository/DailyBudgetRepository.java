package com.app.financeiro.dailybudget.repository;

import com.app.financeiro.dailybudget.model.DailyBudget;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface DailyBudgetRepository extends MongoRepository<DailyBudget, String> {
    Optional<DailyBudget> findFirstByUserIdOrderByCalculatedAtDesc(String userId);
}
