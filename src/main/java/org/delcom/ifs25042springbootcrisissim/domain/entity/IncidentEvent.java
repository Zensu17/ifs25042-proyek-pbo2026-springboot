package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;
import java.util.UUID;

public class IncidentEvent {

    private final String id;
    private final String incidentId;
    private final String actorUserId;
    private final IncidentEventType type;
    private final String summary;
    private final Instant occurredAt;

    public IncidentEvent(String incidentId, String actorUserId, IncidentEventType type, String summary) {
        this(UUID.randomUUID().toString(), incidentId, actorUserId, type, summary, Instant.now());
    }

    public IncidentEvent(String id, String incidentId, String actorUserId, IncidentEventType type,
                         String summary, Instant occurredAt) {
        this.id = requiredText(id, "ID event");
        this.incidentId = requiredText(incidentId, "ID insiden");
        this.actorUserId = requiredText(actorUserId, "ID pelaku");
        if (type == null) {
            throw new ValidationException("Jenis aktivitas wajib diisi.");
        }
        this.type = type;
        this.summary = requiredText(summary, "Ringkasan aktivitas");
        if (occurredAt == null) {
            throw new ValidationException("Waktu aktivitas wajib diisi.");
        }
        this.occurredAt = occurredAt;
    }

    private static String requiredText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(label + " tidak boleh kosong.");
        }
        return value.trim();
    }

    public String getId() {
        return id;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public String getActorUserId() {
        return actorUserId;
    }

    public IncidentEventType getType() {
        return type;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}