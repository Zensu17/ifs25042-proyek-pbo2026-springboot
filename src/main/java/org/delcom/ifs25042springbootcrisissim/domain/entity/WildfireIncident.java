package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;

public class WildfireIncident extends AbstractDisasterIncident {

    private double windSpeedKmh;
    private int hotspotCount;

    public WildfireIncident(String userId, String title, String description, String location,
                            int affectedPeople, String coverImagePath,
                            double windSpeedKmh, int hotspotCount) {
        super(userId, title, description, location, affectedPeople, coverImagePath);
        validateWildfireParams(windSpeedKmh, hotspotCount);
        this.windSpeedKmh = windSpeedKmh;
        this.hotspotCount = hotspotCount;
        recalculateSeverity();
    }

    public WildfireIncident(String id, String userId, String title, String description, String location,
                            IncidentStatus status, int affectedPeople, double severityScore,
                            String coverImagePath, Instant createdAt,
                            double windSpeedKmh, int hotspotCount) {
        super(id, userId, title, description, location, status, affectedPeople, severityScore, coverImagePath, createdAt);
        validateWildfireParams(windSpeedKmh, hotspotCount);
        this.windSpeedKmh = windSpeedKmh;
        this.hotspotCount = hotspotCount;
    }

    private static void validateWildfireParams(double windSpeedKmh, int hotspotCount) {
        if (windSpeedKmh < 0.0) {
            throw new ValidationException("Kecepatan angin tidak boleh negatif.");
        }
        if (hotspotCount < 0) {
            throw new ValidationException("Jumlah titik api tidak boleh negatif.");
        }
    }

    public void updateWildfireParameters(double windSpeedKmh, int hotspotCount) {
        validateWildfireParams(windSpeedKmh, hotspotCount);
        this.windSpeedKmh = windSpeedKmh;
        this.hotspotCount = hotspotCount;
        recalculateSeverity();
    }

    @Override
    public IncidentType getIncidentType() {
        return IncidentType.WILDFIRE;
    }

    @Override
    public double calculateSeverityIndex() {
        double score = (hotspotCount / 20.0) * 5.0 + (windSpeedKmh / 80.0) * 5.0;
        return Math.min(10.0, score);
    }

    @Override
    public void simulateHourlyProgression() {
        this.hotspotCount += (int) Math.ceil(windSpeedKmh / 20.0);
        recalculateSeverity();
    }

    public double getWindSpeedKmh() {
        return windSpeedKmh;
    }

    public int getHotspotCount() {
        return hotspotCount;
    }
}

