package com.app.financeiro.transactions.repository;

import com.app.financeiro.transactions.model.Transaction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends MongoRepository<Transaction, String> {
    List<Transaction> findByUserId(String userId);
    Optional<Transaction> findByIdAndUserId(String id, String userId);
    long deleteByIdAndUserId(String id, String userId);
    List<Transaction> findByUserIdAndTransactionDateBetween(
        String userId, LocalDate from, LocalDate to);
}
