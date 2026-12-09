package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum IncidentType {
    FLOOD("Banjir"),
    EARTHQUAKE("Gempa Bumi"),
    WILDFIRE("Kebakaran Hutan");

    private final String label;

    IncidentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

