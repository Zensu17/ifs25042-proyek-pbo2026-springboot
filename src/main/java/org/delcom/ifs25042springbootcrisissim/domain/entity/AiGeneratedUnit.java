package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

/**
 * Preview candidate for an AI-generated response unit before persistence.
 */
public class AiGeneratedUnit {

    private final UnitType unitType;
    private final String unitName;
    private final int capacity;
    private final String rationale;

    public AiGeneratedUnit(UnitType unitType, String unitName, int capacity, String rationale) {
        if (unitType == null) {
            throw new ValidationException("Tipe unit AI wajib diisi.");
        }
        if (unitName == null || unitName.isBlank()) {
            throw new ValidationException("Nama unit AI tidak boleh kosong.");
        }
        this.unitType = unitType;
        this.unitName = unitName.trim();
        this.capacity = Math.min(500, Math.max(1, capacity));
        this.rationale = rationale == null || rationale.isBlank()
                ? "Unit respon hasil rekomendasi AI."
                : rationale.trim();
    }

    public ResponseUnit toDomainUnit(String userId) {
        return switch (unitType) {
            case MEDICAL -> new MedicalTeam(userId, unitName, capacity);
            case SAR -> new SearchAndRescueUnit(userId, unitName, capacity);
            case LOGISTICS -> new LogisticsConvoy(userId, unitName, capacity);
        };
    }

    public UnitType getUnitType() {
        return unitType;
    }

    public String getUnitName() {
        return unitName;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getRationale() {
        return rationale;
    }
}
