package com.queenbee.api.mqtt;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MqttTelemetryPayload(
        @JsonProperty("hive_id") UUID hiveId,
        @JsonProperty("site_id") UUID siteId,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("position_lat") Double positionLat,
        @JsonProperty("position_lon") Double positionLon,
        @JsonProperty("weight_kg") BigDecimal weightKg,
        @JsonProperty("temp_internal_c") BigDecimal tempInternalC,
        @JsonProperty("temp_external_c") BigDecimal tempExternalC,
        @JsonProperty("humidity_pct") BigDecimal humidityPct,
        @JsonProperty("acoustic_activity_score") BigDecimal acousticActivityScore,
        @JsonProperty("battery_pct") Integer batteryPct,
        @JsonProperty("frame_counter") Integer frameCounter
) {
}
