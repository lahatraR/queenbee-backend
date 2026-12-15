package com.queenbee.api.terrain.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import com.queenbee.api.terrain.entity.DecisionRecolte;
import com.queenbee.api.terrain.entity.Recolte;

public interface RecolteRepository extends JpaRepository<Recolte, UUID> {

    Page<Recolte> findByIdRuche(UUID idRuche, Pageable pageable);

    Page<Recolte> findByDecisionRecolte(DecisionRecolte decisionRecolte, Pageable pageable);

    Page<Recolte> findByIdRucheAndDecisionRecolte(UUID idRuche, DecisionRecolte decisionRecolte, Pageable pageable);

    @Query(
            value = """
                    SELECT rec.* FROM queenbee.recolte rec
                    JOIN queenbee.ruche r ON r.id_ruche = rec.id_ruche
                    WHERE r.id_site IN :siteIds
                    """,
            countQuery = """
                    SELECT count(*) FROM queenbee.recolte rec
                    JOIN queenbee.ruche r ON r.id_ruche = rec.id_ruche
                    WHERE r.id_site IN :siteIds
                    """,
            nativeQuery = true
    )
    Page<Recolte> findAllBySiteIds(@Param("siteIds") Collection<UUID> siteIds, Pageable pageable);

    @Query(
            value = """
                    SELECT rec.* FROM queenbee.recolte rec
                    WHERE (CAST(:since AS timestamptz) IS NULL OR rec.date_decision >= CAST(:since AS timestamptz))
                    ORDER BY rec.date_recolte DESC, rec.id_recolte
                    """,
            nativeQuery = true
    )
    List<Recolte> findForSyncPull(@Param("since") Instant since);

    @Query(
            value = """
                    SELECT rec.* FROM queenbee.recolte rec
                    JOIN queenbee.ruche r ON r.id_ruche = rec.id_ruche
                    WHERE r.id_site IN :siteIds
                      AND (CAST(:since AS timestamptz) IS NULL OR rec.date_decision >= CAST(:since AS timestamptz))
                    ORDER BY rec.date_recolte DESC, rec.id_recolte
                    """,
            nativeQuery = true
    )
    List<Recolte> findForSyncPullBySiteIds(@Param("siteIds") Collection<UUID> siteIds, @Param("since") Instant since);
}
