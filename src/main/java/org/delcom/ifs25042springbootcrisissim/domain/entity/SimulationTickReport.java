package org.delcom.ifs25042springbootcrisissim.domain.entity;

import java.util.List;

/**
 * Pure Java summary of a multi-hour simulation advance across open incidents.
 */
public class SimulationTickReport {

    private final int hoursSimulated;
    private final int incidentsProcessed;
    private final double averageSeverityBefore;
    private final double averageSeverityAfter;
    private final int affectedBefore;
    private final int affectedAfter;
    private final List<String> incidentSummaries;

    public SimulationTickReport(int hoursSimulated,
                                int incidentsProcessed,
                                double averageSeverityBefore,
                                double averageSeverityAfter,
                                int affectedBefore,
                                int affectedAfter,
                                List<String> incidentSummaries) {
        this.hoursSimulated = hoursSimulated;
        this.incidentsProcessed = incidentsProcessed;
        this.averageSeverityBefore = averageSeverityBefore;
        this.averageSeverityAfter = averageSeverityAfter;
        this.affectedBefore = affectedBefore;
        this.affectedAfter = affectedAfter;
        this.incidentSummaries = incidentSummaries == null ? List.of() : List.copyOf(incidentSummaries);
    }

    public int getHoursSimulated() {
        return hoursSimulated;
    }

    public int getIncidentsProcessed() {
        return incidentsProcessed;
    }

    public double getAverageSeverityBefore() {
        return averageSeverityBefore;
    }

    public double getAverageSeverityAfter() {
        return averageSeverityAfter;
    }

    public int getAffectedBefore() {
        return affectedBefore;
    }

    public int getAffectedAfter() {
        return affectedAfter;
    }

    public List<String> getIncidentSummaries() {
        return incidentSummaries;
    }
}
