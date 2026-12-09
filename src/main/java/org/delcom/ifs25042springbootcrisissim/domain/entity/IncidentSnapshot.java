package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.time.Instant;

public record IncidentSnapshot(
        String id,
        String userId,
        IncidentDetails details,
        IncidentStatus status,
        double severityScore,
        Instant createdAt
) {
}
