package com.app.financeiro.taxes.repository;

import com.app.financeiro.taxes.model.TaxReservation;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TaxReservationRepository extends MongoRepository<TaxReservation, String> {
    Optional<TaxReservation> findByWorkspaceIdAndCompetence(String workspaceId, String competence);
    List<TaxReservation> findByWorkspaceIdOrderByCompetenceDesc(String workspaceId);
}
