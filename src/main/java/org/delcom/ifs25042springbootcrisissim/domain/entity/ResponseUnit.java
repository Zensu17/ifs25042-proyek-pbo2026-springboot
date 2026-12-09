package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public abstract class ResponseUnit {

    private final String id;
    private final String userId;
    private String unitName;
    private UnitStatus status;
    private String assignedIncidentId;
    private int capacity;
    private final Instant createdAt;

    protected ResponseUnit(String userId, String unitName, int capacity) {
        this(UUID.randomUUID().toString(), userId, unitName, UnitStatus.STANDBY, null, capacity, Instant.now());
    }

    protected ResponseUnit(String id, String userId, String unitName, UnitStatus status,
                           String assignedIncidentId, int capacity, Instant createdAt) {
        if (id == null || id.isBlank()) {
            throw new ValidationException("ID unit tidak boleh kosong.");
        }
        if (userId == null || userId.isBlank()) {
            throw new ValidationException("ID user unit tidak boleh kosong.");
        }
        if (unitName == null || unitName.isBlank()) {
            throw new ValidationException("Nama unit tidak boleh kosong.");
        }
        if (status == null) {
            throw new ValidationException("Status unit wajib diisi.");
        }
        if (capacity <= 0) {
            throw new ValidationException("Kapasitas unit harus lebih dari 0.");
        }
        this.id = id.trim();
        this.userId = userId.trim();
        this.unitName = unitName.trim();
        this.status = status;
        this.assignedIncidentId = assignedIncidentId;
        this.capacity = capacity;
        this.createdAt = Objects.requireNonNullElseGet(createdAt, Instant::now);
    }

    public abstract UnitType getUnitType();

    public abstract void applyReliefEffect(AbstractDisasterIncident incident);

    public void deployTo(String incidentId) {
        if (incidentId == null || incidentId.isBlank()) {
            throw new ValidationException("ID insiden tujuan wajib diisi.");
        }
        if (status != UnitStatus.STANDBY) {
            throw new ValidationException("Hanya unit berstatus Siaga (STANDBY) yang dapat ditugaskan.");
        }
        this.status = UnitStatus.DEPLOYED;
        this.assignedIncidentId = incidentId.trim();
    }

    public void recall() {
        this.status = UnitStatus.STANDBY;
        this.assignedIncidentId = null;
    }

    public void setMaintenance() {
        if (status == UnitStatus.DEPLOYED) {
            throw new ValidationException("Unit yang sedang bertugas harus ditarik terlebih dahulu sebelum perawatan.");
        }
        this.status = UnitStatus.MAINTENANCE;
    }

    public void markStandby() {
        this.status = UnitStatus.STANDBY;
        this.assignedIncidentId = null;
    }

    public void updateDetails(String unitName, int capacity) {
        if (unitName == null || unitName.isBlank()) {
            throw new ValidationException("Nama unit tidak boleh kosong.");
        }
        if (capacity <= 0) {
            throw new ValidationException("Kapasitas unit harus lebih dari 0.");
        }
        this.unitName = unitName.trim();
        this.capacity = capacity;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getUnitName() {
        return unitName;
    }

    public UnitStatus getStatus() {
        return status;
    }

    public String getAssignedIncidentId() {
        return assignedIncidentId;
    }

    public int getCapacity() {
        return capacity;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

