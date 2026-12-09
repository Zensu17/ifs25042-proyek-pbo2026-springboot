package org.delcom.ifs25042springbootcrisissim.framework.view;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.MedicalTeam;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandCenterViewTest {

    @Test
    void startsAtIncidentStepWhenNoIncidentIsOpen() {
        assertEquals(1, CommandCenterView.nextWorkflowStep(false, false));
        assertEquals(1, CommandCenterView.nextWorkflowStep(List.of(), Map.of()));
    }

    @Test
    void movesToUnitAssignmentWhenIncidentIsOpenWithoutAssignedUnit() {
        assertEquals(2, CommandCenterView.nextWorkflowStep(true, false));
    }

    @Test
    void staysOnUnitAssignmentWhenAnotherOpenIncidentStillHasNoUnit() {
        FloodIncident covered = new FloodIncident("u1", "Banjir Balige", "D", "Balige", 100, null, 150, 10);
        EarthquakeIncident uncovered = new EarthquakeIncident("u1", "Gempa Tarutung", "D", "Tarutung", 200, null, 6.2, 10);
        MedicalTeam med = new MedicalTeam("u1", "Med-1", 10);

        assertEquals(2, CommandCenterView.nextWorkflowStep(
                List.of(covered, uncovered),
                Map.of(covered.getId(), List.of(med))
        ));
    }

    @Test
    void movesToSimulationWhenAnOpenIncidentHasAnAssignedUnit() {
        assertEquals(3, CommandCenterView.nextWorkflowStep(true, true));
    }

    @Test
    void movesToSimulationOnlyWhenAllOpenIncidentsHaveAssignedUnits() {
        FloodIncident covered = new FloodIncident("u1", "Banjir Balige", "D", "Balige", 100, null, 150, 10);
        MedicalTeam med = new MedicalTeam("u1", "Med-1", 10);

        assertEquals(3, CommandCenterView.nextWorkflowStep(
                List.of(covered),
                Map.of(covered.getId(), List.of(med))
        ));
    }
}