package com.queenbee.api.referentiel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CooperativeRepository extends JpaRepository<Cooperative, UUID> {
    List<Cooperative> findByActifCooperativeTrueOrderByNomCooperativeAsc();

    List<Cooperative> findAllByOrderByNomCooperativeAsc();
}
