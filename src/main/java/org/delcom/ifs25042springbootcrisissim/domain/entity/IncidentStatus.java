package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum IncidentStatus {
    REPORTED("Dilaporkan"),
    ACTIVE("Aktif"),
    CONTAINED("Tertangani"),
    RESOLVED("Selesai");

    private final String label;

    IncidentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

