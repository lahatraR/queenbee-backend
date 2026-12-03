package com.queenbee.api.admin.dto;

import com.queenbee.api.admin.entity.Deploiement;
import com.queenbee.api.admin.entity.Environnement;
import com.queenbee.api.admin.entity.Incident;
import com.queenbee.api.admin.entity.ServiceApp;

import java.util.List;

public record InfrastructureResponse(
        List<Environnement> environnements,
        List<ServiceApp> services,
        List<Deploiement> derniersDeploiements,
        List<Incident> incidentsOuverts
) {
}
