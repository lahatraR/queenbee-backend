package com.queenbee.api.ruche.service;

import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.GeoUtils;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import org.locationtech.jts.geom.Point;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.ruche.dto.MesureResponse;
import com.queenbee.api.ruche.entity.Mesure;
import com.queenbee.api.ruche.entity.Ruche;
import com.queenbee.api.ruche.repository.MesureRepository;
import com.queenbee.api.ruche.repository.RucheRepository;

@Service
@Transactional(readOnly = true)
public class MesureService {

    private final MesureRepository mesureRepository;
    private final RucheRepository rucheRepository;
    private final PerimetreService perimetreService;

    public MesureService(MesureRepository mesureRepository,
                         RucheRepository rucheRepository,
                         PerimetreService perimetreService) {
        this.mesureRepository = mesureRepository;
        this.rucheRepository = rucheRepository;
        this.perimetreService = perimetreService;
    }

    public List<MesureResponse> getMesures(UUID userId, Role role, UUID rucheId,
                                           Instant de, Instant a, String pas) {
        if (!rucheRepository.existsById(rucheId)) {
            throw new ResourceNotFoundException("Ruche", rucheId);
        }
        perimetreService.assertCanAccessHive(userId, role, rucheId);

        Instant end = a != null ? a : Instant.now();
        Instant start = de != null ? de : end.minus(24, ChronoUnit.HOURS);
        if (start.isAfter(end)) {
            throw new BusinessException("Start timestamp 'de' must be before 'a'", HttpStatus.BAD_REQUEST);
        }

        List<Mesure> mesures = mesureRepository
                .findByIdRucheAndHorodatageMesureBetweenOrderByHorodatageMesureAsc(rucheId, start, end);

        if (pas == null || pas.isBlank() || "RAW".equalsIgnoreCase(pas.trim())) {
            return mesures.stream().map(MesureResponse::from).toList();
        }

        Duration step = parseStep(pas.trim());
        return downsample(mesures, step);
    }

    @Transactional
    public Optional<Mesure> ingestIdempotent(UUID rucheId, Instant timestamp, int frameCounter,
                                             Double lon, Double lat,
                                             BigDecimal weightKg, BigDecimal tempInternalC,
                                             BigDecimal tempExternalC, BigDecimal humidityPct,
                                             BigDecimal acousticScore, Integer batteryPct) {
        if (!rucheRepository.existsById(rucheId)) {
            throw new ResourceNotFoundException("Ruche", rucheId);
        }
        if (mesureRepository.existsByIdRucheAndHorodatageMesureAndCompteurTrame(rucheId, timestamp, frameCounter)) {
            return Optional.empty();
        }

        Point position = (lon != null && lat != null) ? GeoUtils.createPoint(lon, lat) : null;
        Mesure mesure = new Mesure(
                timestamp,
                frameCounter,
                position,
                weightKg,
                tempInternalC,
                tempExternalC,
                humidityPct,
                acousticScore,
                batteryPct,
                rucheId
        );
        try {
            return Optional.of(mesureRepository.save(mesure));
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate frame on (id_ruche, horodatage_mesure, compteur_trame)
            return Optional.empty();
        }
    }

    private Duration parseStep(String pas) {
        String lower = pas.toLowerCase();
        try {
            if (lower.startsWith("pt") || lower.startsWith("p")) {
                Duration d = Duration.parse(pas.toUpperCase());
                if (d.isZero() || d.isNegative()) {
                    throw new BusinessException("Invalid step 'pas': " + pas, HttpStatus.BAD_REQUEST);
                }
                return d;
            }
            if (lower.endsWith("m")) {
                long minutes = Long.parseLong(lower.substring(0, lower.length() - 1));
                if (minutes <= 0) {
                    throw new BusinessException("Invalid step 'pas': " + pas, HttpStatus.BAD_REQUEST);
                }
                return Duration.ofMinutes(minutes);
            }
            if (lower.endsWith("h")) {
                long hours = Long.parseLong(lower.substring(0, lower.length() - 1));
                if (hours <= 0) {
                    throw new BusinessException("Invalid step 'pas': " + pas, HttpStatus.BAD_REQUEST);
                }
                return Duration.ofHours(hours);
            }
            if (lower.endsWith("d") || lower.endsWith("j")) {
                long days = Long.parseLong(lower.substring(0, lower.length() - 1));
                if (days <= 0) {
                    throw new BusinessException("Invalid step 'pas': " + pas, HttpStatus.BAD_REQUEST);
                }
                return Duration.ofDays(days);
            }
            throw new BusinessException("Unsupported step 'pas': " + pas + " (expected e.g. 15m, 1h, 6h, 1d)", HttpStatus.BAD_REQUEST);
        } catch (NumberFormatException | java.time.format.DateTimeParseException ex) {
            throw new BusinessException("Invalid step 'pas': " + pas, HttpStatus.BAD_REQUEST);
        }
    }

    private List<MesureResponse> downsample(List<Mesure> mesures, Duration step) {
        long stepSeconds = step.getSeconds();
        Map<Long, List<Mesure>> buckets = new LinkedHashMap<>();
        for (Mesure m : mesures) {
            long bucket = m.getHorodatageMesure().getEpochSecond() / stepSeconds;
            buckets.computeIfAbsent(bucket, k -> new ArrayList<>()).add(m);
        }
        List<MesureResponse> result = new ArrayList<>(buckets.size());
        for (Map.Entry<Long, List<Mesure>> entry : buckets.entrySet()) {
            List<Mesure> group = entry.getValue();
            Mesure last = group.get(group.size() - 1);
            Instant bucketStart = Instant.ofEpochSecond(entry.getKey() * stepSeconds);
            result.add(new MesureResponse(
                    last.getIdMesure(),
                    bucketStart,
                    last.getCompteurTrame(),
                    GeoUtils.getLongitude(last.getPositionMesure()),
                    GeoUtils.getLatitude(last.getPositionMesure()),
                    averageBigDecimal(group.stream().map(Mesure::getPoidsKg).toList(), 2),
                    averageBigDecimal(group.stream().map(Mesure::getTempInterneC).toList(), 2),
                    averageBigDecimal(group.stream().map(Mesure::getTempExterneC).toList(), 2),
                    averageBigDecimal(group.stream().map(Mesure::getHumiditePct).toList(), 2),
                    averageBigDecimal(group.stream().map(Mesure::getScoreAcoustique).toList(), 3),
                    averageInteger(group.stream().map(Mesure::getBatteriePct).toList()),
                    last.getIdRuche()
            ));
        }
        return result;
    }

    private BigDecimal averageBigDecimal(List<BigDecimal> values, int scale) {
        List<BigDecimal> nonNull = values.stream().filter(Objects::nonNull).toList();
        if (nonNull.isEmpty()) {
            return null;
        }
        BigDecimal sum = nonNull.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(nonNull.size()), scale, RoundingMode.HALF_UP);
    }

    private Integer averageInteger(List<Integer> values) {
        List<Integer> nonNull = values.stream().filter(Objects::nonNull).toList();
        if (nonNull.isEmpty()) {
            return null;
        }
        long sum = nonNull.stream().mapToLong(Integer::longValue).sum();
        return (int) Math.round((double) sum / nonNull.size());
    }
}
