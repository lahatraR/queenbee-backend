package com.queenbee.api.ruche;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PasserelleRepository extends JpaRepository<Passerelle, UUID> {
    List<Passerelle> findByIdSite(UUID idSite);

    Optional<Passerelle> findByGatewayEui(String gatewayEui);
}
