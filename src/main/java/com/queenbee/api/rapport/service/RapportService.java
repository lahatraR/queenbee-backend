package com.queenbee.api.rapport.service;

import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import com.queenbee.api.rapport.dto.CreateRapportRequest;
import com.queenbee.api.rapport.dto.RapportResponse;
import com.queenbee.api.rapport.dto.SendRapportRequest;
import com.queenbee.api.rapport.entity.RapportImpact;
import com.queenbee.api.rapport.entity.StatutRapport;
import com.queenbee.api.rapport.repository.RapportImpactRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Impact report generation, PDF rendering, and distribution service.
 */
@Service
public class RapportService {

    private static final Logger log = LoggerFactory.getLogger(RapportService.class);

    private final RapportImpactRepository rapportRepository;
    private final PerimetreService perimetreService;
    private final JdbcTemplate jdbcTemplate;
    private final RestClient restClient;
    private final String emailWebhookUrl;

    @Autowired
    public RapportService(
            RapportImpactRepository rapportRepository,
            PerimetreService perimetreService,
            JdbcTemplate jdbcTemplate,
            @Autowired(required = false) RestClient.Builder restClientBuilder,
            @Value("${queenbee.notifications.email-url:}") String emailWebhookUrl) {
        this.rapportRepository = rapportRepository;
        this.perimetreService = perimetreService;
        this.jdbcTemplate = jdbcTemplate;
        this.restClient = (restClientBuilder != null ? restClientBuilder : RestClient.builder()).build();
        this.emailWebhookUrl = emailWebhookUrl;
    }

    @Transactional
    public RapportResponse createRapport(UUID authorId, Role role, CreateRapportRequest req) {
        if (req.periodeFin().isBefore(req.periodeDebut())) {
            throw new BusinessException(
                    "periodeFin must be on or after periodeDebut",
                    HttpStatus.BAD_REQUEST,
                    "INVALID_REPORT_PERIOD"
            );
        }
        if (req.idSite() != null) {
            perimetreService.assertCanAccessSite(authorId, role, req.idSite());
        }

        Map<String, Object> summary = computeSummary(req);

        RapportImpact rapport = new RapportImpact();
        rapport.setTitre(req.titre());
        rapport.setTypeRapport(req.typeRapport() != null && !req.typeRapport().isBlank()
                ? req.typeRapport()
                : "IMPACTS_COOPERATIVE");
        rapport.setPeriodeDebut(req.periodeDebut());
        rapport.setPeriodeFin(req.periodeFin());
        rapport.setDonneesResume(summary);
        rapport.setIdSite(req.idSite());
        rapport.setIdCooperative(req.idCooperative());
        rapport.setIdAuteur(authorId);
        rapport.setStatut(StatutRapport.GENERE);
        rapport.setGenereLe(Instant.now());

        RapportImpact saved = rapportRepository.save(rapport);
        saved.setCleStockage("rapports/" + saved.getIdRapport() + ".pdf");
        saved = rapportRepository.save(saved);

        return RapportResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public byte[] generatePdf(UUID rapportId, UUID userId, Role role) {
        RapportImpact rapport = findAndAuthorize(rapportId, userId, role);

        List<String> lines = new ArrayList<>();
        lines.add("QueenBee - Rapport d'Impact");
        lines.add("Titre: " + rapport.getTitre());
        lines.add("Type: " + rapport.getTypeRapport());
        lines.add("Periode: " + rapport.getPeriodeDebut() + " -> " + rapport.getPeriodeFin());
        lines.add("Statut: " + rapport.getStatut());
        if (rapport.getDonneesResume() != null) {
            for (Map.Entry<String, Object> entry : rapport.getDonneesResume().entrySet()) {
                lines.add(" - " + entry.getKey() + ": " + entry.getValue());
            }
        }
        return renderSimplePdf(lines);
    }

    @Transactional
    public RapportResponse sendRapport(UUID rapportId, UUID userId, Role role, SendRapportRequest req) {
        RapportImpact rapport = findAndAuthorize(rapportId, userId, role);

        if (emailWebhookUrl != null && !emailWebhookUrl.isBlank()) {
            try {
                restClient.post()
                        .uri(emailWebhookUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "recipients", req.destinataires(),
                                "subject", "QueenBee - " + rapport.getTitre(),
                                "rapportId", rapport.getIdRapport().toString(),
                                "summary", rapport.getDonneesResume() != null ? rapport.getDonneesResume() : Map.of()
                        ))
                        .retrieve()
                        .toBodilessEntity();
            } catch (Exception ex) {
                log.warn("Failed to dispatch report {} via email webhook: {}", rapportId, ex.getMessage());
            }
        }

        rapport.setEnvoyeLe(Instant.now());
        rapport.setStatut(StatutRapport.ENVOYE);
        return RapportResponse.from(rapportRepository.save(rapport));
    }

    private RapportImpact findAndAuthorize(UUID rapportId, UUID userId, Role role) {
        RapportImpact rapport = rapportRepository.findById(rapportId)
                .orElseThrow(() -> new ResourceNotFoundException("RapportImpact", rapportId));
        if (rapport.getIdSite() != null) {
            perimetreService.assertCanAccessSite(userId, role, rapport.getIdSite());
        }
        return rapport;
    }

    private Map<String, Object> computeSummary(CreateRapportRequest req) {
        StringBuilder filter = new StringBuilder();
        List<Object> args = new ArrayList<>();
        args.add(req.periodeDebut());
        args.add(req.periodeFin());

        if (req.idSite() != null) {
            filter.append(" AND r.id_site = ?");
            args.add(req.idSite());
        }
        if (req.idCooperative() != null) {
            filter.append(" AND a.id_cooperative = ?");
            args.add(req.idCooperative());
        }

        String sql = """
                SELECT
                    COALESCE(SUM(rc.quantite_kg), 0) AS recolte_kg,
                    COUNT(DISTINCT rc.id_recolte) AS nb_recoltes,
                    COUNT(DISTINCT r.id_ruche) AS nb_ruches,
                    COUNT(DISTINCT r.id_apiculteur) AS nb_apiculteurs
                FROM queenbee.ruche r
                JOIN queenbee.apiculteur a ON a.id_utilisateur = r.id_apiculteur
                LEFT JOIN queenbee.recolte rc ON rc.id_ruche = r.id_ruche
                    AND rc.date_recolte BETWEEN ? AND ?
                    AND (rc.decision_recolte IS NULL OR rc.decision_recolte <> 'REJETEE')
                WHERE 1=1
                """ + filter;

        Map<String, Object> result = new LinkedHashMap<>();
        jdbcTemplate.query(sql, rs -> {
            BigDecimal recolteKg = rs.getBigDecimal("recolte_kg");
            result.put("recolteKg", recolteKg != null ? recolteKg : BigDecimal.ZERO);
            result.put("nombreRecoltes", rs.getLong("nb_recoltes"));
            result.put("nombreRuches", rs.getLong("nb_ruches"));
            result.put("apiculteursImpactes", rs.getLong("nb_apiculteurs"));
        }, args.toArray());
        return result;
    }

    /**
     * Generates a minimal, valid PDF 1.4 document without external dependencies.
     */
    private byte[] renderSimplePdf(List<String> lines) {
        StringBuilder stream = new StringBuilder("BT\n/F1 12 Tf\n50 760 Td\n16 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            String safe = lines.get(i)
                    .replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)");
            if (i == 0) {
                stream.append("(").append(safe).append(") Tj\n");
            } else {
                stream.append("T* (").append(safe).append(") Tj\n");
            }
        }
        stream.append("ET\n");
        byte[] streamBytes = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        List<String> objects = List.of(
                "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
                "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
                "4 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n" + stream + "endstream\nendobj\n",
                "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        );

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (String obj : objects) {
            offsets.add(pdf.length());
            pdf.append(obj);
        }
        int xrefOffset = pdf.length();
        pdf.append("xref\n0 ").append(objects.size() + 1).append("\n");
        pdf.append("0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            pdf.append(String.format("%010d 00000 n \n", offsets.get(i)));
        }
        pdf.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
        pdf.append("startxref\n").append(xrefOffset).append("\n%%EOF\n");
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }
}
