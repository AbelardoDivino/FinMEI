package com.app.financeiro.payments.repository;

import com.app.financeiro.payments.model.WebhookEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface WebhookEventRepository extends MongoRepository<WebhookEvent, String> {
}
