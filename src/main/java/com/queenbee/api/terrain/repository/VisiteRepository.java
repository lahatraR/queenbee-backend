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
import com.queenbee.api.terrain.entity.Visite;

public interface VisiteRepository extends JpaRepository<Visite, UUID> {

    Page<Visite> findByIdRuche(UUID idRuche, Pageable pageable);

    Page<Visite> findByIdRucheAndDateRealisationIsNullAndVisiteAnnuleeLeIsNull(UUID idRuche, Pageable pageable);

    Page<Visite> findByDateRealisationIsNullAndVisiteAnnuleeLeIsNull(Pageable pageable);

    Page<Visite> findByIdRucheAndDateRealisationIsNotNull(UUID idRuche, Pageable pageable);

    @Query(
            value = """
                    SELECT v.* FROM queenbee.visite v
                    JOIN queenbee.ruche r ON r.id_ruche = v.id_ruche
                    WHERE r.id_site IN :siteIds
                    """,
            countQuery = """
                    SELECT count(*) FROM queenbee.visite v
                    JOIN queenbee.ruche r ON r.id_ruche = v.id_ruche
                    WHERE r.id_site IN :siteIds
                    """,
            nativeQuery = true
    )
    Page<Visite> findAllBySiteIds(@Param("siteIds") Collection<UUID> siteIds, Pageable pageable);

    @Query(
            value = """
                    SELECT v.* FROM queenbee.visite v
                    JOIN queenbee.ruche r ON r.id_ruche = v.id_ruche
                    WHERE r.id_site IN :siteIds
                      AND v.date_realisation IS NULL
                      AND v.visite_annulee_le IS NULL
                    """,
            countQuery = """
                    SELECT count(*) FROM queenbee.visite v
                    JOIN queenbee.ruche r ON r.id_ruche = v.id_ruche
                    WHERE r.id_site IN :siteIds
                      AND v.date_realisation IS NULL
                      AND v.visite_annulee_le IS NULL
                    """,
            nativeQuery = true
    )
    Page<Visite> findPendingBySiteIds(@Param("siteIds") Collection<UUID> siteIds, Pageable pageable);

    @Query(
            value = """
                    SELECT v.* FROM queenbee.visite v
                    WHERE (CAST(:since AS timestamptz) IS NULL
                           OR v.date_realisation >= CAST(:since AS timestamptz)
                           OR v.visite_annulee_le >= CAST(:since AS timestamptz))
                    ORDER BY v.id_visite
                    """,
            nativeQuery = true
    )
    List<Visite> findForSyncPull(@Param("since") Instant since);

    @Query(
            value = """
                    SELECT v.* FROM queenbee.visite v
                    JOIN queenbee.ruche r ON r.id_ruche = v.id_ruche
                    WHERE r.id_site IN :siteIds
                      AND (CAST(:since AS timestamptz) IS NULL
                           OR v.date_realisation >= CAST(:since AS timestamptz)
                           OR v.visite_annulee_le >= CAST(:since AS timestamptz))
                    ORDER BY v.id_visite
                    """,
            nativeQuery = true
    )
    List<Visite> findForSyncPullBySiteIds(@Param("siteIds") Collection<UUID> siteIds, @Param("since") Instant since);
}
