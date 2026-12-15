package com.queenbee.api.ruche.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Prediction;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    List<Prediction> findByIdRucheOrderByCalculeeLeDesc(UUID idRuche);
}
