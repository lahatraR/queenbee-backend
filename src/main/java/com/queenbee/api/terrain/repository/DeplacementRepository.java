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
import com.queenbee.api.terrain.entity.Deplacement;

public interface DeplacementRepository extends JpaRepository<Deplacement, UUID> {

    Page<Deplacement> findByIdRuche(UUID idRuche, Pageable pageable);

    @Query(
            value = """
                    SELECT d.* FROM queenbee.deplacement d
                    WHERE (CAST(:since AS timestamptz) IS NULL
                           OR d.date_debut_deplacement >= CAST(:since AS timestamptz)
                           OR d.date_fin_deplacement >= CAST(:since AS timestamptz)
                           OR d.deplacement_annule_le >= CAST(:since AS timestamptz))
                    ORDER BY d.date_debut_deplacement DESC, d.id_deplacement
                    """,
            nativeQuery = true
    )
    List<Deplacement> findForSyncPull(@Param("since") Instant since);

    @Query(
            value = """
                    SELECT d.* FROM queenbee.deplacement d
                    JOIN queenbee.ruche r ON r.id_ruche = d.id_ruche
                    WHERE r.id_site IN :siteIds
                      AND (CAST(:since AS timestamptz) IS NULL
                           OR d.date_debut_deplacement >= CAST(:since AS timestamptz)
                           OR d.date_fin_deplacement >= CAST(:since AS timestamptz)
                           OR d.deplacement_annule_le >= CAST(:since AS timestamptz))
                    ORDER BY d.date_debut_deplacement DESC, d.id_deplacement
                    """,
            nativeQuery = true
    )
    List<Deplacement> findForSyncPullBySiteIds(@Param("siteIds") Collection<UUID> siteIds, @Param("since") Instant since);
}
