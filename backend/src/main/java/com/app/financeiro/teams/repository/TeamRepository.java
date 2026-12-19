package com.app.financeiro.teams.repository;

import com.app.financeiro.teams.model.Team;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface TeamRepository extends MongoRepository<Team, String> {
    Optional<Team> findByOwnerId(String ownerId);
    Optional<Team> findByMemberIdsContaining(String userId);
}
