package com.queenbee.api.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.ruche.entity.Mesure;
import com.queenbee.api.ruche.service.MesureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MqttTelemetryListenerTest {

    @Mock
    private MesureService mesureService;

    private MqttTelemetryListener listener;

    private final UUID hiveId = UUID.fromString("a5000000-0000-4000-8000-000000000001");

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        listener = new MqttTelemetryListener(objectMapper, mesureService);
    }

    @Test
    void onPayload_validJson_persistsMeasurement() {
        String json = """
                {
                  "hive_id": "a5000000-0000-4000-8000-000000000001",
                  "site_id": "a1000000-0000-4000-8000-000000000001",
                  "timestamp": "2027-03-14T08:15:00Z",
                  "position_lat": 12.5833,
                  "position_lon": -16.2833,
                  "weight_kg": 34.20,
                  "temp_internal_c": 34.80,
                  "temp_external_c": 27.10,
                  "humidity_pct": 58.00,
                  "acoustic_activity_score": 0.720,
                  "battery_pct": 91,
                  "frame_counter": 1003
                }
                """;
        when(mesureService.ingestIdempotent(any(), any(), anyInt(), any(), any(),
                any(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.of(mock(Mesure.class)));

        listener.onPayload(json);

        verify(mesureService).ingestIdempotent(
                hiveId,
                Instant.parse("2027-03-14T08:15:00Z"),
                1003,
                -16.2833,
                12.5833,
                new BigDecimal("34.20"),
                new BigDecimal("34.80"),
                new BigDecimal("27.10"),
                new BigDecimal("58.00"),
                new BigDecimal("0.720"),
                91
        );
    }

    @Test
    void onPayload_malformedJson_isIgnored() {
        listener.onPayload("{not-valid-json");

        verify(mesureService, never()).ingestIdempotent(
                any(), any(), anyInt(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void onPayload_missingRequiredFields_isIgnored() {
        String json = """
                {
                  "hive_id": "a5000000-0000-4000-8000-000000000001",
                  "weight_kg": 34.20
                }
                """;

        listener.onPayload(json);

        verify(mesureService, never()).ingestIdempotent(
                any(), any(), anyInt(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void onPayload_unknownHive_isIgnoredGracefully() {
        String json = """
                {
                  "hive_id": "a5000000-0000-4000-8000-000000000099",
                  "timestamp": "2027-03-14T08:15:00Z",
                  "frame_counter": 1
                }
                """;
        when(mesureService.ingestIdempotent(any(), any(), anyInt(), any(), any(),
                any(), any(), any(), any(), any(), any()))
                .thenThrow(new ResourceNotFoundException("Ruche", "a5000000-0000-4000-8000-000000000099"));

        listener.onPayload(json);

        verify(mesureService).ingestIdempotent(
                UUID.fromString("a5000000-0000-4000-8000-000000000099"),
                Instant.parse("2027-03-14T08:15:00Z"),
                1,
                null, null, null, null, null, null, null, null);
    }
}
