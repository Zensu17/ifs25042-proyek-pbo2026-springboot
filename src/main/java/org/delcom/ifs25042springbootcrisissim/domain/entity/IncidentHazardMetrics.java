package org.delcom.ifs25042springbootcrisissim.domain.entity;

public record IncidentHazardMetrics(
        double waterLevelCm,
        double floodedAreaSqKm,
        double magnitude,
        double depthKm,
        double windSpeedKmh,
        int hotspotCount
) {
}
