package com.queenbee.api.ruche;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    List<Prediction> findByIdRucheOrderByCalculeeLeDesc(UUID idRuche);
}
