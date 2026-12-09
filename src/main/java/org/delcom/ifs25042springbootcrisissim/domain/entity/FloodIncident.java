package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;

public class FloodIncident extends AbstractDisasterIncident {

    private double waterLevelCm;
    private double floodedAreaSqKm;

    public FloodIncident(String userId, String title, String description, String location,
                         int affectedPeople, String coverImagePath,
                         double waterLevelCm, double floodedAreaSqKm) {
        super(userId, title, description, location, affectedPeople, coverImagePath);
        validateFloodParams(waterLevelCm, floodedAreaSqKm);
        this.waterLevelCm = waterLevelCm;
        this.floodedAreaSqKm = floodedAreaSqKm;
        recalculateSeverity();
    }

    public FloodIncident(String id, String userId, String title, String description, String location,
                         IncidentStatus status, int affectedPeople, double severityScore,
                         String coverImagePath, Instant createdAt,
                         double waterLevelCm, double floodedAreaSqKm) {
        super(id, userId, title, description, location, status, affectedPeople, severityScore, coverImagePath, createdAt);
        validateFloodParams(waterLevelCm, floodedAreaSqKm);
        this.waterLevelCm = waterLevelCm;
        this.floodedAreaSqKm = floodedAreaSqKm;
    }

    private static void validateFloodParams(double waterLevelCm, double floodedAreaSqKm) {
        if (waterLevelCm < 0) {
            throw new ValidationException("Tinggi muka air tidak boleh negatif.");
        }
        if (floodedAreaSqKm < 0) {
            throw new ValidationException("Luas genangan tidak boleh negatif.");
        }
    }

    public void updateFloodParameters(double waterLevelCm, double floodedAreaSqKm) {
        validateFloodParams(waterLevelCm, floodedAreaSqKm);
        this.waterLevelCm = waterLevelCm;
        this.floodedAreaSqKm = floodedAreaSqKm;
        recalculateSeverity();
    }

    @Override
    public IncidentType getIncidentType() {
        return IncidentType.FLOOD;
    }

    @Override
    public double calculateSeverityIndex() {
        double score = (waterLevelCm / 300.0) * 6.0 + (floodedAreaSqKm / 50.0) * 4.0;
        return Math.min(10.0, score);
    }

    @Override
    public void simulateHourlyProgression() {
        this.waterLevelCm += 15.0;
        this.floodedAreaSqKm += 1.5;
        recalculateSeverity();
    }

    public double getWaterLevelCm() {
        return waterLevelCm;
    }

    public double getFloodedAreaSqKm() {
        return floodedAreaSqKm;
    }
}

