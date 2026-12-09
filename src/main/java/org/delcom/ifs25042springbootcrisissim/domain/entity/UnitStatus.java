package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum UnitStatus {
    STANDBY("Siaga"),
    DEPLOYED("Bertugas"),
    MAINTENANCE("Perawatan");

    private final String label;

    UnitStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

