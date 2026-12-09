package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.time.Instant;

public class MedicalTeam extends ResponseUnit {

    public MedicalTeam(String userId, String unitName, int capacity) {
        super(userId, unitName, capacity);
    }

    public MedicalTeam(String id, String userId, String unitName, UnitStatus status,
                       String assignedIncidentId, int capacity, Instant createdAt) {
        super(id, userId, unitName, status, assignedIncidentId, capacity, createdAt);
    }

    @Override
    public UnitType getUnitType() {
        return UnitType.MEDICAL;
    }

    @Override
    public void applyReliefEffect(AbstractDisasterIncident incident) {
        incident.reduceAffectedPeople(getCapacity() * 5);
        incident.reduceSeverity(0.4);
    }
}

