package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public abstract class AbstractDisasterIncident {

    private final String id;
    private final String userId;
    private String title;
    private String description;
    private String location;
    private IncidentStatus status;
    private int affectedPeople;
    private double severityScore;
    private String coverImagePath;
    private final Instant createdAt;

    protected AbstractDisasterIncident(String userId, String title, String description, String location,
                                       int affectedPeople, String coverImagePath) {
        this(UUID.randomUUID().toString(), userId, title, description, location,
                IncidentStatus.REPORTED, affectedPeople, 0.0, coverImagePath, Instant.now());
    }

    protected AbstractDisasterIncident(String id, String userId, String title, String description, String location,
                                       IncidentStatus status, int affectedPeople, double severityScore,
                                       String coverImagePath, Instant createdAt) {
        validateText(id, "ID insiden");
        validateText(userId, "ID user");
        validateText(title, "Judul insiden");
        validateText(description, "Deskripsi insiden");
        validateText(location, "Lokasi insiden");
        if (status == null) {
            throw new ValidationException("Status insiden wajib diisi.");
        }
        if (affectedPeople < 0) {
            throw new ValidationException("Jumlah terdampak tidak boleh negatif.");
        }
        this.id = id.trim();
        this.userId = userId.trim();
        this.title = title.trim();
        this.description = description.trim();
        this.location = location.trim();
        this.status = status;
        this.affectedPeople = affectedPeople;
        this.severityScore = clampSeverity(severityScore);
        this.coverImagePath = coverImagePath;
        this.createdAt = Objects.requireNonNullElseGet(createdAt, Instant::now);
    }

    public abstract IncidentType getIncidentType();

    public abstract double calculateSeverityIndex();

    public abstract void simulateHourlyProgression();

    public final void recalculateSeverity() {
        this.severityScore = clampSeverity(calculateSeverityIndex());
    }

    public void adjustSeverityTo(double targetScore) {
        this.severityScore = clampSeverity(targetScore);
    }

    public void reduceSeverity(double delta) {
        if (delta > 0) {
            this.severityScore = clampSeverity(this.severityScore - delta);
        }
    }

    public void reduceAffectedPeople(int delta) {
        if (delta > 0) {
            this.affectedPeople = Math.max(0, this.affectedPeople - delta);
        }
    }

    public void increaseAffectedPeople(int delta) {
        if (delta > 0) {
            this.affectedPeople += delta;
        }
    }

    public void activate() {
        if (status == IncidentStatus.RESOLVED) {
            throw new ValidationException("Insiden yang sudah selesai tidak dapat diaktifkan kembali.");
        }
        this.status = IncidentStatus.ACTIVE;
    }

    public void contain() {
        if (status == IncidentStatus.RESOLVED) {
            throw new ValidationException("Insiden yang sudah selesai tidak dapat diubah ke tertangani.");
        }
        this.status = IncidentStatus.CONTAINED;
    }

    public void resolve() {
        this.status = IncidentStatus.RESOLVED;
        this.severityScore = 0.0;
    }

    public void updateCommonFields(String title, String description, String location,
                                   int affectedPeople, String coverImagePath) {
        validateText(title, "Judul insiden");
        validateText(description, "Deskripsi insiden");
        validateText(location, "Lokasi insiden");
        if (affectedPeople < 0) {
            throw new ValidationException("Jumlah terdampak tidak boleh negatif.");
        }
        this.title = title.trim();
        this.description = description.trim();
        this.location = location.trim();
        this.affectedPeople = affectedPeople;
        this.coverImagePath = coverImagePath;
    }

    public boolean isOpen() {
        return status == IncidentStatus.REPORTED || status == IncidentStatus.ACTIVE;
    }

    protected static void validateText(String value, String fieldLabel) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldLabel + " tidak boleh kosong.");
        }
    }

    protected static double clampSeverity(double score) {
        double bounded = Math.min(10.0, Math.max(0.0, score));
        return Math.round(bounded * 100.0) / 100.0;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public int getAffectedPeople() {
        return affectedPeople;
    }

    public double getSeverityScore() {
        return severityScore;
    }

    public String getCoverImagePath() {
        return coverImagePath;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

