package com.queenbee.api.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.auth.entity.Appareil;

public interface AppareilRepository extends JpaRepository<Appareil, UUID> {

    Optional<Appareil> findByRefreshTokenHashAndSessionRevoqueeLeIsNull(String refreshTokenHash);

    List<Appareil> findByIdUtilisateurAndSessionRevoqueeLeIsNull(UUID idUtilisateur);
}
