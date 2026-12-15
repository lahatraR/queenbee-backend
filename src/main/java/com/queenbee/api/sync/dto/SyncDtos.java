package com.queenbee.api.sync.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.queenbee.api.terrain.dto.TerrainDtos.DeplacementResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.RecolteResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.VisiteResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.queenbee.api.sync.entity.ConflitSync;
import com.queenbee.api.sync.entity.ResolutionSync;
import com.queenbee.api.sync.entity.TypeObjetConflit;

/**
 * Request and response DTOs for offline synchronization and conflict resolution.
 */
public final class SyncDtos {

    private SyncDtos() {
    }

    public record SyncPushRequest(
            @NotNull UUID idSynchronisation,
            UUID idAppareil,
            UUID idEnvironnement,
            @NotNull @Size(max = 50) @Valid List<SyncPushItem> items
    ) {
    }

    public record SyncPushItem(
            @NotNull TypeObjetConflit typeObjet,
            @NotNull UUID idObjet,
            @NotNull Integer versionClient,
            @NotNull JsonNode payload
    ) {
    }

    public record SyncPushResponse(
            UUID idSynchronisation,
            boolean idempotentReplay,
            Instant debutSynchro,
            Instant finSynchro,
            int nbRecus,
            int nbRejetes,
            List<ConflitSyncResponse> conflits
    ) {
    }

    public record SyncPullResponse(
            Instant nouveauCurseur,
            List<VisiteResponse> visites,
            List<RecolteResponse> recoltes,
            List<DeplacementResponse> deplacements
    ) {
    }

    public record ConflitSyncResponse(
            UUID idConflit,
            UUID idSynchronisation,
            TypeObjetConflit typeObjetConflit,
            UUID idObjetConflit,
            Integer versionClient,
            Integer versionServeur,
            Instant detecteLe,
            ResolutionSync resolution,
            Instant resoluLe
    ) {
        public static ConflitSyncResponse from(ConflitSync conflit) {
            return new ConflitSyncResponse(
                    conflit.getIdConflit(),
                    conflit.getIdSynchronisation(),
                    conflit.getTypeObjetConflit(),
                    conflit.getIdObjetConflit(),
                    conflit.getVersionClient(),
                    conflit.getVersionServeur(),
                    conflit.getDetecteLe(),
                    conflit.getResolution(),
                    conflit.getResoluLe()
            );
        }
    }

    public record ResolveConflitRequest(
            @NotNull ResolutionSync resolution
    ) {
    }
}
