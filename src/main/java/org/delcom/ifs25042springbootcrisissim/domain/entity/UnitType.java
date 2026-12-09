package org.delcom.ifs25042springbootcrisissim.domain.entity;

public enum UnitType {
    MEDICAL("Tim Medis"),
    SAR("Tim SAR"),
    LOGISTICS("Konvoi Logistik");

    private final String label;

    UnitType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

