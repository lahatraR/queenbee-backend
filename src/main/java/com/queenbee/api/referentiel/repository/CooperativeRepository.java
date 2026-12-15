package com.queenbee.api.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
import com.queenbee.api.referentiel.entity.Cooperative;

public interface CooperativeRepository extends JpaRepository<Cooperative, UUID> {
    List<Cooperative> findByActifCooperativeTrueOrderByNomCooperativeAsc();

    List<Cooperative> findAllByOrderByNomCooperativeAsc();
}
