package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.time.Instant;

public class SearchAndRescueUnit extends ResponseUnit {

    public SearchAndRescueUnit(String userId, String unitName, int capacity) {
        super(userId, unitName, capacity);
    }

    public SearchAndRescueUnit(String id, String userId, String unitName, UnitStatus status,
                               String assignedIncidentId, int capacity, Instant createdAt) {
        super(id, userId, unitName, status, assignedIncidentId, capacity, createdAt);
    }

    @Override
    public UnitType getUnitType() {
        return UnitType.SAR;
    }

    @Override
    public void applyReliefEffect(AbstractDisasterIncident incident) {
        if (incident instanceof FloodIncident || incident instanceof EarthquakeIncident) {
            incident.reduceSeverity(1.3);
        } else {
            incident.reduceSeverity(0.5);
        }
    }
}

