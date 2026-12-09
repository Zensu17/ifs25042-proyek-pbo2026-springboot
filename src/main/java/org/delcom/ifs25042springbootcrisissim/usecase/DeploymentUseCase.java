package org.delcom.ifs25042springbootcrisissim.usecase;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.LogisticsConvoy;
import org.delcom.ifs25042springbootcrisissim.domain.entity.MedicalTeam;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SearchAndRescueUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.EntityNotFoundException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IResponseUnitRepository;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class DeploymentUseCase {

    private static final String UNIT_PREFIX = "Unit ";

    private final IResponseUnitRepository unitRepository;
    private final IIncidentRepository incidentRepository;
    private final IIncidentEventRepository eventRepository;

    public DeploymentUseCase(IResponseUnitRepository unitRepository,
                             IIncidentRepository incidentRepository,
                             IIncidentEventRepository eventRepository) {
        this.unitRepository = Objects.requireNonNull(unitRepository, "unitRepository wajib diisi");
        this.incidentRepository = Objects.requireNonNull(incidentRepository, "incidentRepository wajib diisi");
        this.eventRepository = Objects.requireNonNull(eventRepository, "eventRepository wajib diisi");
    }

    public ResponseUnit createUnit(String userId, UnitType unitType, String unitName, int capacity) {
        if (unitType == null) {
            throw new ValidationException("Tipe unit respon wajib dipilih.");
        }
        ResponseUnit unit = switch (unitType) {
            case MEDICAL -> new MedicalTeam(userId, unitName, capacity);
            case SAR -> new SearchAndRescueUnit(userId, unitName, capacity);
            case LOGISTICS -> new LogisticsConvoy(userId, unitName, capacity);
        };
        return unitRepository.save(unit);
    }

    public ResponseUnit updateUnit(String userId, String unitId, String unitName, int capacity) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        unit.updateDetails(unitName, capacity);
        return unitRepository.save(unit);
    }

    public void deleteUnit(String userId, String unitId) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        if (unit.getStatus() == UnitStatus.DEPLOYED) {
            throw new ValidationException("Unit yang sedang bertugas harus ditarik sebelum dihapus.");
        }
        unitRepository.deleteById(unitId);
    }

    public void forceDeleteUnit(String userId, String unitId) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        String previousIncidentId = unit.getAssignedIncidentId();
        if (unit.getStatus() == UnitStatus.DEPLOYED) {
            unit.recall();
        }
        unitRepository.deleteById(unitId);
        recordRecallIfAssigned(previousIncidentId, userId,
                UNIT_PREFIX + unit.getUnitName() + " ditarik dan dihapus dari armada.");
    }

    public int deleteUnits(String userId, List<String> unitIds, boolean recallDeployed) {
        if (unitIds == null || unitIds.isEmpty()) {
            throw new ValidationException("Pilih minimal satu unit untuk dihapus.");
        }
        for (String unitId : unitIds) {
            if (recallDeployed) {
                forceDeleteUnit(userId, unitId);
            } else {
                deleteUnit(userId, unitId);
            }
        }
        return unitIds.size();
    }

    public int deleteAllUserUnits(String userId) {
        List<ResponseUnit> units = unitRepository.findByUserId(userId);
        for (ResponseUnit unit : units) {
            String previousIncidentId = unit.getAssignedIncidentId();
            if (unit.getStatus() == UnitStatus.DEPLOYED) {
                unit.recall();
            }
            unitRepository.deleteById(unit.getId());
            recordRecallIfAssigned(previousIncidentId, userId,
                    UNIT_PREFIX + unit.getUnitName() + " ditarik dan dihapus dari armada.");
        }
        return units.size();
    }

    public int recallAllUserUnits(String userId) {
        List<ResponseUnit> deployed = unitRepository.findByUserId(userId).stream()
                .filter(u -> u.getStatus() == UnitStatus.DEPLOYED)
                .toList();
        if (!deployed.isEmpty()) {
            List<String> incidentIds = deployed.stream()
                    .map(ResponseUnit::getAssignedIncidentId)
                    .toList();
            deployed.forEach(ResponseUnit::recall);
            unitRepository.saveAll(deployed);
            for (int i = 0; i < deployed.size(); i++) {
                recordRecallIfAssigned(incidentIds.get(i), userId,
                        UNIT_PREFIX + deployed.get(i).getUnitName() + " ditarik ke status Siaga.");
            }
        }
        return deployed.size();
    }

    public ResponseUnit deployUnit(String userId, String unitId, String incidentId) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        AbstractDisasterIncident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException("Insiden tujuan tidak ditemukan."));
        if (!incident.getUserId().equals(userId)) {
            throw new ValidationException("Anda hanya dapat menugaskan unit ke insiden milik Anda sendiri.");
        }
        if (!incident.isOpen()) {
            throw new ValidationException("Unit hanya dapat ditugaskan ke insiden yang masih dilaporkan atau aktif.");
        }
        unit.deployTo(incidentId);
        boolean activated = false;
        if (incident.getStatus() == IncidentStatus.REPORTED) {
            incident.activate();
            incidentRepository.save(incident);
            activated = true;
        }
        ResponseUnit saved = unitRepository.save(unit);
        recordEvent(incident.getId(), userId, IncidentEventType.UNIT_ASSIGNED,
                UNIT_PREFIX + saved.getUnitName() + " (" + saved.getUnitType().getLabel()
                        + ") ditugaskan ke " + incident.getTitle() + ".");
        if (activated) {
            recordEvent(incident.getId(), userId, IncidentEventType.STATUS_CHANGED,
                    "Status insiden otomatis aktif setelah unit ditugaskan.");
        }
        return saved;
    }

    public ResponseUnit recallUnit(String userId, String unitId) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        String previousIncidentId = unit.getAssignedIncidentId();
        unit.recall();
        ResponseUnit saved = unitRepository.save(unit);
        recordRecallIfAssigned(previousIncidentId, userId,
                UNIT_PREFIX + saved.getUnitName() + " ditarik kembali ke status Siaga.");
        return saved;
    }

    public ResponseUnit setMaintenance(String userId, String unitId) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        unit.setMaintenance();
        return unitRepository.save(unit);
    }

    public ResponseUnit markStandby(String userId, String unitId) {
        ResponseUnit unit = requireOwnedUnit(userId, unitId);
        unit.markStandby();
        return unitRepository.save(unit);
    }

    public List<ResponseUnit> listUserUnits(String userId) {
        return unitRepository.findByUserId(userId);
    }

    public List<ResponseUnit> listUnitsForAdmin(User requester, String targetUserId) {
        if (requester == null || !requester.isAdmin()) {
            throw new ValidationException("Hanya ADMIN yang dapat melihat unit milik pengguna lain.");
        }
        return unitRepository.findByUserId(targetUserId);
    }

    private void recordRecallIfAssigned(String incidentId, String actorUserId, String summary) {
        if (incidentId != null) {
            recordEvent(incidentId, actorUserId, IncidentEventType.UNIT_RECALLED, summary);
        }
    }

    private void recordEvent(String incidentId, String actorUserId, IncidentEventType type, String summary) {
        List<IncidentEvent> existing = eventRepository.findByIncidentId(incidentId);
        long nowMillis = System.currentTimeMillis();
        Instant occurredAt = existing.isEmpty()
                ? Instant.ofEpochMilli(nowMillis)
                : Instant.ofEpochMilli(Math.max(nowMillis, existing.getFirst().getOccurredAt().toEpochMilli() + 1L));
        eventRepository.save(new IncidentEvent(
                UUID.randomUUID().toString(), incidentId, actorUserId, type, summary, occurredAt));
    }

    private ResponseUnit requireOwnedUnit(String userId, String unitId) {
        ResponseUnit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new EntityNotFoundException("Unit respon tidak ditemukan."));
        if (!unit.getUserId().equals(userId)) {
            throw new ValidationException("Anda tidak memiliki akses ke unit respon ini.");
        }
        return unit;
    }
}

