package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum IncidentStatusFilter {
    ALL("Semua"),
    ACTIVE("Aktif"),
    CONTAINED("Tertangani"),
    RESOLVED("Selesai");

    private final String label;

    IncidentStatusFilter(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean matches(IncidentStatus status) {
        return switch (this) {
            case ALL -> true;
            case ACTIVE -> status == IncidentStatus.REPORTED || status == IncidentStatus.ACTIVE;
            case CONTAINED -> status == IncidentStatus.CONTAINED;
            case RESOLVED -> status == IncidentStatus.RESOLVED;
        };
    }
}

