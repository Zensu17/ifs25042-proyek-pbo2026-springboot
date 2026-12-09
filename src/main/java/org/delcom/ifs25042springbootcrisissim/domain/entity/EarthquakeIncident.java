package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;

public class EarthquakeIncident extends AbstractDisasterIncident {

    private double magnitude;
    private double depthKm;

    public EarthquakeIncident(String userId, String title, String description, String location,
                              int affectedPeople, String coverImagePath,
                              double magnitude, double depthKm) {
        super(userId, title, description, location, affectedPeople, coverImagePath);
        validateEarthquakeParams(magnitude, depthKm);
        this.magnitude = magnitude;
        this.depthKm = depthKm;
        recalculateSeverity();
    }

    public EarthquakeIncident(String id, String userId, String title, String description, String location,
                              IncidentStatus status, int affectedPeople, double severityScore,
                              String coverImagePath, Instant createdAt,
                              double magnitude, double depthKm) {
        super(id, userId, title, description, location, status, affectedPeople, severityScore, coverImagePath, createdAt);
        validateEarthquakeParams(magnitude, depthKm);
        this.magnitude = magnitude;
        this.depthKm = depthKm;
    }

    private static void validateEarthquakeParams(double magnitude, double depthKm) {
        if (magnitude < 0.0 || magnitude > 10.0) {
            throw new ValidationException("Magnitudo gempa harus berada pada rentang 0.0 - 10.0.");
        }
        if (depthKm <= 0.0) {
            throw new ValidationException("Kedalaman gempa harus lebih dari 0 km.");
        }
    }

    public void updateEarthquakeParameters(double magnitude, double depthKm) {
        validateEarthquakeParams(magnitude, depthKm);
        this.magnitude = magnitude;
        this.depthKm = depthKm;
        recalculateSeverity();
    }

    @Override
    public IncidentType getIncidentType() {
        return IncidentType.EARTHQUAKE;
    }

    @Override
    public double calculateSeverityIndex() {
        double raw = (magnitude * 1.15) - (depthKm / 100.0);
        return Math.min(10.0, Math.max(0.0, raw));
    }

    @Override
    public void simulateHourlyProgression() {
        int extraPeople = (int) Math.ceil(getAffectedPeople() * 0.10);
        increaseAffectedPeople(extraPeople);
        recalculateSeverity();
    }

    public double getMagnitude() {
        return magnitude;
    }

    public double getDepthKm() {
        return depthKm;
    }
}

