package org.delcom.ifs25042springbootcrisissim.domain.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;

import java.util.List;

public interface ICrisisAiService {

    List<AiGeneratedIncident> generateIncidents(String prompt);

    List<AiGeneratedUnit> generateUnits(String prompt);

    AiCrisisScenario generateFullScenario(String prompt);

    AiTacticalPlan recommendDeployments(
            List<AbstractDisasterIncident> activeIncidents,
            List<ResponseUnit> standbyUnits
    );

    List<String> generateActionChecklist(AbstractDisasterIncident incident);
}
