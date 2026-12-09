package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum IncidentEventType {
    INCIDENT_CREATED("Insiden dicatat"),
    INCIDENT_UPDATED("Data insiden diperbarui"),
    STATUS_CHANGED("Status insiden diperbarui"),
    UNIT_ASSIGNED("Unit ditugaskan"),
    UNIT_RECALLED("Unit ditarik"),
    UNIT_STATUS_CHANGED("Status unit diperbarui"),
    SIMULATION_ADVANCED("Simulasi dijalankan"),
    OPERATOR_NOTE("Catatan operator");

    private final String label;

    IncidentEventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}