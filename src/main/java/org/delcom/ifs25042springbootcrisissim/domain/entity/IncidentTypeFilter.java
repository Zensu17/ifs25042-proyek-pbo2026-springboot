package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum IncidentTypeFilter {
    ALL("Semua"),
    FLOOD("Banjir"),
    EARTHQUAKE("Gempa Bumi"),
    WILDFIRE("Kebakaran Hutan");

    private final String label;

    IncidentTypeFilter(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean matches(IncidentType type) {
        return switch (this) {
            case ALL -> true;
            case FLOOD -> type == IncidentType.FLOOD;
            case EARTHQUAKE -> type == IncidentType.EARTHQUAKE;
            case WILDFIRE -> type == IncidentType.WILDFIRE;
        };
    }
}

