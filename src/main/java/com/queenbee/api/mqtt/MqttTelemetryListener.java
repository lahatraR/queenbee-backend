package com.queenbee.api.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.ruche.entity.Mesure;
import com.queenbee.api.ruche.service.MesureService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class MqttTelemetryListener {

    private static final Logger log = LoggerFactory.getLogger(MqttTelemetryListener.class);

    private final ObjectMapper objectMapper;
    private final MesureService mesureService;

    public MqttTelemetryListener(ObjectMapper objectMapper, MesureService mesureService) {
        this.objectMapper = objectMapper;
        this.mesureService = mesureService;
    }

    public void onPayload(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            log.warn("Ignoring empty MQTT telemetry payload");
            return;
        }

        MqttTelemetryPayload payload;
        try {
            payload = objectMapper.readValue(rawJson, MqttTelemetryPayload.class);
        } catch (JsonProcessingException ex) {
            log.warn("Ignoring malformed MQTT telemetry JSON: {}", ex.getMessage());
            return;
        }

        if (payload.hiveId() == null || payload.timestamp() == null || payload.frameCounter() == null) {
            log.warn("Ignoring incomplete MQTT telemetry payload (missing hive_id, timestamp, or frame_counter)");
            return;
        }
        if (payload.frameCounter() < 0) {
            log.warn("Ignoring MQTT telemetry payload with negative frame_counter={} for hive={}",
                    payload.frameCounter(), payload.hiveId());
            return;
        }

        try {
            Optional<Mesure> saved = mesureService.ingestIdempotent(
                    payload.hiveId(),
                    payload.timestamp(),
                    payload.frameCounter(),
                    payload.positionLon(),
                    payload.positionLat(),
                    payload.weightKg(),
                    payload.tempInternalC(),
                    payload.tempExternalC(),
                    payload.humidityPct(),
                    payload.acousticActivityScore(),
                    payload.batteryPct()
            );
            if (saved.isEmpty()) {
                log.debug("Duplicate MQTT frame ignored: hive={}, timestamp={}, counter={}",
                        payload.hiveId(), payload.timestamp(), payload.frameCounter());
            }
        } catch (ResourceNotFoundException ex) {
            log.warn("Ignoring MQTT telemetry for unknown hive={}: {}", payload.hiveId(), ex.getMessage());
        }
    }
}
