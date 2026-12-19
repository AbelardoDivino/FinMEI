package com.app.financeiro.subscriptions.repository;

import com.app.financeiro.subscriptions.model.Subscription;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface SubscriptionRepository extends MongoRepository<Subscription, String> {
    Optional<Subscription> findFirstByWorkspaceIdOrderByCreatedAtDesc(String workspaceId);
    Optional<Subscription> findByProviderSubscriptionId(String providerSubscriptionId);
}
