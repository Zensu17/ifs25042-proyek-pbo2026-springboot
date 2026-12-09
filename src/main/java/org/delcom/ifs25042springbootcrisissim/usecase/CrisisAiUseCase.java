package org.delcom.ifs25042springbootcrisissim.usecase;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.exception.EntityNotFoundException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.ICrisisAiService;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IResponseUnitRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CrisisAiUseCase {

    private static final int MAX_PREVIEW_SAVE = 10;

    public record SavedScenarioResult(
            List<AbstractDisasterIncident> incidents,
            List<ResponseUnit> units
    ) {
    }

    private final ICrisisAiService crisisAiService;
    private final IIncidentRepository incidentRepository;
    private final IResponseUnitRepository unitRepository;
    private final DeploymentUseCase deploymentUseCase;

    public CrisisAiUseCase(ICrisisAiService crisisAiService,
                           IIncidentRepository incidentRepository,
                           IResponseUnitRepository unitRepository,
                           DeploymentUseCase deploymentUseCase) {
        this.crisisAiService = Objects.requireNonNull(crisisAiService, "crisisAiService wajib diisi");
        this.incidentRepository = Objects.requireNonNull(incidentRepository, "incidentRepository wajib diisi");
        this.unitRepository = Objects.requireNonNull(unitRepository, "unitRepository wajib diisi");
        this.deploymentUseCase = Objects.requireNonNull(deploymentUseCase, "deploymentUseCase wajib diisi");
    }

    public List<AiGeneratedIncident> generatePreview(String prompt) {
        return crisisAiService.generateIncidents(requirePrompt(prompt));
    }

    public List<AbstractDisasterIncident> saveGeneratedIncidents(String userId, List<AiGeneratedIncident> selectedDrafts) {
        requireUserId(userId);
        if (selectedDrafts == null || selectedDrafts.isEmpty()) {
            throw new ValidationException("Pilih minimal 1 kandidat insiden untuk disimpan.");
        }
        if (selectedDrafts.size() > MAX_PREVIEW_SAVE) {
            throw new ValidationException("Maksimal " + MAX_PREVIEW_SAVE + " insiden per penyimpanan AI.");
        }
        List<AbstractDisasterIncident> entities = selectedDrafts.stream()
                .map(draft -> draft.toDomainIncident(userId))
                .toList();
        return incidentRepository.saveAll(entities);
    }

    public List<AiGeneratedUnit> generateUnitPreview(String prompt) {
        return crisisAiService.generateUnits(requirePrompt(prompt));
    }

    public List<ResponseUnit> saveGeneratedUnits(String userId, List<AiGeneratedUnit> selectedDrafts) {
        requireUserId(userId);
        if (selectedDrafts == null || selectedDrafts.isEmpty()) {
            throw new ValidationException("Pilih minimal 1 kandidat unit respon untuk disimpan.");
        }
        if (selectedDrafts.size() > MAX_PREVIEW_SAVE) {
            throw new ValidationException("Maksimal " + MAX_PREVIEW_SAVE + " unit respon per penyimpanan AI.");
        }
        List<ResponseUnit> units = selectedDrafts.stream()
                .map(draft -> draft.toDomainUnit(userId))
                .toList();
        return unitRepository.saveAll(units);
    }

    public AiCrisisScenario generateFullScenarioPreview(String prompt) {
        return crisisAiService.generateFullScenario(requirePrompt(prompt));
    }

    public SavedScenarioResult saveFullScenario(String userId,
                                                List<AiGeneratedIncident> selectedIncidents,
                                                List<AiGeneratedUnit> selectedUnits) {
        requireUserId(userId);
        List<AiGeneratedIncident> safeIncidents = selectedIncidents == null ? List.of() : selectedIncidents;
        List<AiGeneratedUnit> safeUnits = selectedUnits == null ? List.of() : selectedUnits;
        if (safeIncidents.isEmpty() && safeUnits.isEmpty()) {
            throw new ValidationException("Pilih minimal 1 insiden atau unit respon untuk disimpan.");
        }
        List<AbstractDisasterIncident> savedIncidents = safeIncidents.isEmpty()
                ? List.of()
                : saveGeneratedIncidents(userId, safeIncidents);
        List<ResponseUnit> savedUnits = safeUnits.isEmpty()
                ? List.of()
                : saveGeneratedUnits(userId, safeUnits);
        return new SavedScenarioResult(savedIncidents, savedUnits);
    }

    public AiTacticalPlan generateTacticalPlan(String userId) {
        List<AbstractDisasterIncident> openIncidents = incidentRepository
                .findByUserId(userId, IncidentStatusFilter.ACTIVE, IncidentTypeFilter.ALL, SortOption.SEVERITY_DESC);
        if (openIncidents.isEmpty()) {
            throw new ValidationException("Tidak ada insiden aktif untuk dianalisis AI Tactical Advisor.");
        }
        List<ResponseUnit> standbyUnits = unitRepository.findByUserId(userId).stream()
                .filter(u -> u.getStatus() == UnitStatus.STANDBY)
                .toList();
        if (standbyUnits.isEmpty()) {
            throw new ValidationException("Tidak ada unit berstatus Siaga (STANDBY) untuk ditugaskan.");
        }

        AiTacticalPlan rawPlan = crisisAiService.recommendDeployments(openIncidents, standbyUnits);
        Map<String, AbstractDisasterIncident> incidentMap = openIncidents.stream()
                .collect(Collectors.toMap(AbstractDisasterIncident::getId, Function.identity()));
        Map<String, ResponseUnit> unitMap = standbyUnits.stream()
                .collect(Collectors.toMap(ResponseUnit::getId, Function.identity()));

        Set<String> usedUnitIds = new HashSet<>();
        List<AiTacticalPlan.Recommendation> validRecommendations = new ArrayList<>();
        for (AiTacticalPlan.Recommendation rec : rawPlan.getRecommendations()) {
            ResponseUnit unit = unitMap.get(rec.unitId());
            AbstractDisasterIncident incident = incidentMap.get(rec.incidentId());
            if (unit != null && incident != null && usedUnitIds.add(unit.getId())) {
                validRecommendations.add(new AiTacticalPlan.Recommendation(
                        unit.getId(),
                        unit.getUnitName(),
                        incident.getId(),
                        incident.getTitle(),
                        rec.rationale()
                ));
            }
        }
        return new AiTacticalPlan(rawPlan.getSituationSummary(), validRecommendations);
    }

    public List<ResponseUnit> executeTacticalPlan(String userId, AiTacticalPlan plan) {
        if (plan == null || plan.getRecommendations().isEmpty()) {
            throw new ValidationException("Tidak ada rekomendasi penugasan yang dapat dijalankan.");
        }
        List<ResponseUnit> deployed = new ArrayList<>();
        for (AiTacticalPlan.Recommendation rec : plan.getRecommendations()) {
            deployed.add(deploymentUseCase.deployUnit(userId, rec.unitId(), rec.incidentId()));
        }
        return deployed;
    }

    public List<String> generateActionChecklist(String userId, String incidentId) {
        requireUserId(userId);
        AbstractDisasterIncident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException("Insiden tidak ditemukan."));
        if (!incident.getUserId().equals(userId)) {
            throw new ValidationException("Anda tidak memiliki akses ke insiden ini.");
        }
        return crisisAiService.generateActionChecklist(incident);
    }

    private static String requirePrompt(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt AI tidak boleh kosong.");
        }
        return prompt.trim();
    }

    private static void requireUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new ValidationException("ID user wajib diisi.");
        }
    }
}
