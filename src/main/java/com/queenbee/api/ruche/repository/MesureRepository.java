package com.queenbee.api.ruche.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Mesure;

public interface MesureRepository extends JpaRepository<Mesure, Long> {
    boolean existsByIdRucheAndHorodatageMesureAndCompteurTrame(
            UUID idRuche, Instant horodatageMesure, int compteurTrame);

    List<Mesure> findByIdRucheAndHorodatageMesureBetweenOrderByHorodatageMesureAsc(
            UUID idRuche, Instant de, Instant a);

    Page<Mesure> findByIdRucheAndHorodatageMesureBetweenOrderByHorodatageMesureAsc(
            UUID idRuche, Instant de, Instant a, Pageable pageable);

    Optional<Mesure> findTopByIdRucheOrderByHorodatageMesureDesc(UUID idRuche);
}
