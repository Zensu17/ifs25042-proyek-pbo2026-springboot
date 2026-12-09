package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.util.List;

public class AiTacticalPlan {

    public record Recommendation(
            String unitId,
            String unitName,
            String incidentId,
            String incidentTitle,
            String rationale
    ) {
    }

    private final String situationSummary;
    private final List<Recommendation> recommendations;

    public AiTacticalPlan(String situationSummary, List<Recommendation> recommendations) {
        this.situationSummary = situationSummary == null || situationSummary.isBlank()
                ? "Ringkasan taktis tidak tersedia."
                : situationSummary.trim();
        this.recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
    }

    public String getSituationSummary() {
        return situationSummary;
    }

    public List<Recommendation> getRecommendations() {
        return recommendations;
    }
}

