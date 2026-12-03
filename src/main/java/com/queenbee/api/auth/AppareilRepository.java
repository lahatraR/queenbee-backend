package com.queenbee.api.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppareilRepository extends JpaRepository<Appareil, UUID> {

    Optional<Appareil> findByRefreshTokenHashAndSessionRevoqueeLeIsNull(String refreshTokenHash);

    List<Appareil> findByIdUtilisateurAndSessionRevoqueeLeIsNull(UUID idUtilisateur);
}
