package com.queenbee.api.ruche.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Capteur;

public interface CapteurRepository extends JpaRepository<Capteur, UUID> {
    List<Capteur> findByIdRuche(UUID idRuche);

    Optional<Capteur> findByDevEui(String devEui);
}
