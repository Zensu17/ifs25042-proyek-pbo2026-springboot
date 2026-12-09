package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.util.Comparator;

public enum SortOption {
    NEWEST_FIRST("Terbaru di atas"),
    OLDEST_FIRST("Terlama di atas"),
    SEVERITY_DESC("Bahaya Tertinggi"),
    AFFECTED_DESC("Korban Terbanyak");

    private final String label;

    SortOption(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public Comparator<AbstractDisasterIncident> comparator() {
        return switch (this) {
            case NEWEST_FIRST -> Comparator.comparing(AbstractDisasterIncident::getCreatedAt).reversed();
            case OLDEST_FIRST -> Comparator.comparing(AbstractDisasterIncident::getCreatedAt);
            case SEVERITY_DESC -> Comparator.comparingDouble(AbstractDisasterIncident::getSeverityScore)
                    .reversed()
                    .thenComparing(AbstractDisasterIncident::getCreatedAt, Comparator.reverseOrder());
            case AFFECTED_DESC -> Comparator.comparingInt(AbstractDisasterIncident::getAffectedPeople)
                    .reversed()
                    .thenComparing(AbstractDisasterIncident::getCreatedAt, Comparator.reverseOrder());
        };
    }
}

