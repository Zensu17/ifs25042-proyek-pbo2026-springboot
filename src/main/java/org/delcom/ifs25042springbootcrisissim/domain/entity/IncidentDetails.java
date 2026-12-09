package org.delcom.ifs25042springbootcrisissim.domain.entity;

public record IncidentDetails(
        String title,
        String description,
        String location,
        int affectedPeople,
        String coverImagePath
) {
}
