package com.app.financeiro.taxes.repository;

import com.app.financeiro.taxes.model.TaxRule;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TaxRuleRepository extends MongoRepository<TaxRule, String> {
    List<TaxRule> findByActiveTrue();
}
