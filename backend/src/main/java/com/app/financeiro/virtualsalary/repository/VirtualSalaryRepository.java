package com.app.financeiro.virtualsalary.repository;

import com.app.financeiro.virtualsalary.model.VirtualSalaryCalculation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface VirtualSalaryRepository extends MongoRepository<VirtualSalaryCalculation, String> {
    Optional<VirtualSalaryCalculation> findFirstByUserIdOrderByCalculatedAtDesc(String userId);
    List<VirtualSalaryCalculation> findByUserIdOrderByCalculatedAtDesc(String userId, Pageable pageable);
}
