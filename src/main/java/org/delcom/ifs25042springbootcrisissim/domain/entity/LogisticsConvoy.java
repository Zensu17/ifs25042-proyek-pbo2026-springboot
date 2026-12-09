package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.time.Instant;

public class LogisticsConvoy extends ResponseUnit {

    public LogisticsConvoy(String userId, String unitName, int capacity) {
        super(userId, unitName, capacity);
    }

    public LogisticsConvoy(String id, String userId, String unitName, UnitStatus status,
                           String assignedIncidentId, int capacity, Instant createdAt) {
        super(id, userId, unitName, status, assignedIncidentId, capacity, createdAt);
    }

    @Override
    public UnitType getUnitType() {
        return UnitType.LOGISTICS;
    }

    @Override
    public void applyReliefEffect(AbstractDisasterIncident incident) {
        incident.reduceSeverity(0.7);
    }
}

