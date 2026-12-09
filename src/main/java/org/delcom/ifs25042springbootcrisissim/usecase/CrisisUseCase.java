package org.delcom.ifs25042springbootcrisissim.usecase;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.LogisticsConvoy;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SimulationTickReport;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.exception.EntityNotFoundException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IResponseUnitRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class CrisisUseCase {

    private static final int MAX_NOTE_LENGTH = 500;

    private final IIncidentRepository incidentRepository;
    private final IResponseUnitRepository unitRepository;
    private final IIncidentEventRepository eventRepository;

    public CrisisUseCase(IIncidentRepository incidentRepository,
                         IResponseUnitRepository unitRepository,
                         IIncidentEventRepository eventRepository) {
        this.incidentRepository = Objects.requireNonNull(incidentRepository, "incidentRepository wajib diisi");
        this.unitRepository = Objects.requireNonNull(unitRepository, "unitRepository wajib diisi");
        this.eventRepository = Objects.requireNonNull(eventRepository, "eventRepository wajib diisi");
    }

    public FloodIncident reportFlood(String userId, String title, String description, String location,
                                     int affectedPeople, String coverImagePath,
                                     double waterLevelCm, double floodedAreaSqKm) {
        FloodIncident incident = new FloodIncident(userId, title, description, location,
                affectedPeople, coverImagePath, waterLevelCm, floodedAreaSqKm);
        return saveCreatedIncident(userId, incident);
    }

    public EarthquakeIncident reportEarthquake(String userId, String title, String description, String location,
                                               int affectedPeople, String coverImagePath,
                                               double magnitude, double depthKm) {
        EarthquakeIncident incident = new EarthquakeIncident(userId, title, description, location,
                affectedPeople, coverImagePath, magnitude, depthKm);
        return saveCreatedIncident(userId, incident);
    }

    public WildfireIncident reportWildfire(String userId, String title, String description, String location,
                                           int affectedPeople, String coverImagePath,
                                           double windSpeedKmh, int hotspotCount) {
        WildfireIncident incident = new WildfireIncident(userId, title, description, location,
                affectedPeople, coverImagePath, windSpeedKmh, hotspotCount);
        return saveCreatedIncident(userId, incident);
    }

    public FloodIncident updateFlood(String userId, String incidentId, String title, String description,
                                     String location, int affectedPeople, String coverImagePath,
                                     double waterLevelCm, double floodedAreaSqKm) {
        AbstractDisasterIncident existing = requireOwnedIncident(userId, incidentId);
        if (!(existing instanceof FloodIncident flood)) {
            throw new ValidationException("Tipe insiden tidak sesuai untuk pembaruan banjir.");
        }
        String resolvedCover = coverImagePath != null ? coverImagePath : flood.getCoverImagePath();
        flood.updateCommonFields(title, description, location, affectedPeople, resolvedCover);
        flood.updateFloodParameters(waterLevelCm, floodedAreaSqKm);
        return saveUpdatedIncident(userId, flood);
    }

    public EarthquakeIncident updateEarthquake(String userId, String incidentId, String title, String description,
                                               String location, int affectedPeople, String coverImagePath,
                                               double magnitude, double depthKm) {
        AbstractDisasterIncident existing = requireOwnedIncident(userId, incidentId);
        if (!(existing instanceof EarthquakeIncident quake)) {
            throw new ValidationException("Tipe insiden tidak sesuai untuk pembaruan gempa bumi.");
        }
        String resolvedCover = coverImagePath != null ? coverImagePath : quake.getCoverImagePath();
        quake.updateCommonFields(title, description, location, affectedPeople, resolvedCover);
        quake.updateEarthquakeParameters(magnitude, depthKm);
        return saveUpdatedIncident(userId, quake);
    }

    public WildfireIncident updateWildfire(String userId, String incidentId, String title, String description,
                                           String location, int affectedPeople, String coverImagePath,
                                           double windSpeedKmh, int hotspotCount) {
        AbstractDisasterIncident existing = requireOwnedIncident(userId, incidentId);
        if (!(existing instanceof WildfireIncident fire)) {
            throw new ValidationException("Tipe insiden tidak sesuai untuk pembaruan kebakaran hutan.");
        }
        String resolvedCover = coverImagePath != null ? coverImagePath : fire.getCoverImagePath();
        fire.updateCommonFields(title, description, location, affectedPeople, resolvedCover);
        fire.updateWildfireParameters(windSpeedKmh, hotspotCount);
        return saveUpdatedIncident(userId, fire);
    }

    public AbstractDisasterIncident updateStatus(String userId, String incidentId, IncidentStatus newStatus) {
        if (newStatus == null) {
            throw new ValidationException("Status insiden baru wajib dipilih.");
        }
        AbstractDisasterIncident incident = requireOwnedIncident(userId, incidentId);
        boolean resolved = false;
        if (newStatus == IncidentStatus.REPORTED) {
            throw new ValidationException("Status insiden tidak dapat dikembalikan ke Dilaporkan.");
        } else if (newStatus == IncidentStatus.ACTIVE) {
            incident.activate();
        } else if (newStatus == IncidentStatus.CONTAINED) {
            incident.contain();
        } else {
            incident.resolve();
            resolved = true;
        }
        AbstractDisasterIncident saved = incidentRepository.save(incident);
        if (resolved) {
            recallAssignedUnits(incidentId, userId, true);
        }
        recordEvent(saved.getId(), userId, IncidentEventType.STATUS_CHANGED,
                "Status insiden diubah menjadi " + saved.getStatus().getLabel() + ".");
        return saved;
    }

    public void deleteIncident(String userId, String incidentId) {
        AbstractDisasterIncident incident = requireOwnedIncident(userId, incidentId);
        deleteSingleOwnedIncident(incident, userId);
    }

    public List<AbstractDisasterIncident> deleteIncidents(String userId, List<String> incidentIds) {
        if (incidentIds == null || incidentIds.isEmpty()) {
            throw new ValidationException("Pilih minimal satu insiden untuk dihapus.");
        }
        List<AbstractDisasterIncident> deleted = new ArrayList<>(incidentIds.size());
        for (String incidentId : incidentIds) {
            AbstractDisasterIncident incident = requireOwnedIncident(userId, incidentId);
            deleteSingleOwnedIncident(incident, userId);
            deleted.add(incident);
        }
        return deleted;
    }

    public List<AbstractDisasterIncident> deleteAllUserIncidents(String userId) {
        List<AbstractDisasterIncident> all = listUserIncidents(
                userId, IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        for (AbstractDisasterIncident incident : all) {
            deleteSingleOwnedIncident(incident, userId);
        }
        return all;
    }

    public List<IncidentEvent> listIncidentEvents(String userId, String incidentId) {
        requireOwnedIncident(userId, incidentId);
        return eventRepository.findByIncidentId(incidentId);
    }

    public List<IncidentEvent> listIncidentEventsForAdmin(User requester, String incidentId) {
        if (requester == null || !requester.isAdmin()) {
            throw new ValidationException("Hanya ADMIN yang dapat melihat riwayat insiden pengguna lain.");
        }
        getIncidentById(incidentId);
        return eventRepository.findByIncidentId(incidentId);
    }

    public IncidentEvent addIncidentNote(String userId, String incidentId, String note) {
        requireOwnedIncident(userId, incidentId);
        if (note == null || note.isBlank()) {
            throw new ValidationException("Catatan operator tidak boleh kosong.");
        }
        String trimmed = note.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new ValidationException("Catatan operator maksimal 500 karakter.");
        }
        return recordEvent(incidentId, userId, IncidentEventType.OPERATOR_NOTE, trimmed);
    }

    public AbstractDisasterIncident getIncidentById(String incidentId) {
        return incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException("Insiden tidak ditemukan."));
    }

    public List<AbstractDisasterIncident> listUserIncidents(String userId, IncidentStatusFilter statusFilter,
                                                            IncidentTypeFilter typeFilter, SortOption sortOption) {
        IncidentStatusFilter resolvedStatus = statusFilter != null ? statusFilter : IncidentStatusFilter.ALL;
        IncidentTypeFilter resolvedType = typeFilter != null ? typeFilter : IncidentTypeFilter.ALL;
        SortOption resolvedSort = sortOption != null ? sortOption : SortOption.NEWEST_FIRST;
        return incidentRepository.findByUserId(userId, resolvedStatus, resolvedType, resolvedSort);
    }

    public List<AbstractDisasterIncident> listIncidentsForAdmin(User requester, String targetUserId,
                                                                IncidentStatusFilter statusFilter,
                                                                IncidentTypeFilter typeFilter, SortOption sortOption) {
        if (requester == null || !requester.isAdmin()) {
            throw new ValidationException("Hanya ADMIN yang dapat melihat insiden pengguna lain.");
        }
        return listUserIncidents(targetUserId, statusFilter, typeFilter, sortOption);
    }

    public List<AbstractDisasterIncident> advanceOneHour(String userId) {
        List<AbstractDisasterIncident> openIncidents = listOpenIncidents(userId);
        if (openIncidents.isEmpty()) {
            return openIncidents;
        }
        List<ResponseUnit> userUnits = unitRepository.findByUserId(userId);
        double[] sevBefore = new double[openIncidents.size()];
        int[] affBefore = new int[openIncidents.size()];
        for (int i = 0; i < openIncidents.size(); i++) {
            AbstractDisasterIncident incident = openIncidents.get(i);
            sevBefore[i] = incident.getSeverityScore();
            affBefore[i] = incident.getAffectedPeople();
            simulateSingleTick(incident, deployedUnitsFor(incident, userUnits));
        }
        incidentRepository.saveAll(openIncidents);
        for (int i = 0; i < openIncidents.size(); i++) {
            AbstractDisasterIncident incident = openIncidents.get(i);
            recordEvent(incident.getId(), userId, IncidentEventType.SIMULATION_ADVANCED,
                    String.format(Locale.US, "Simulasi +1 jam: bahaya %.2f -> %.2f, korban %d -> %d",
                            sevBefore[i], incident.getSeverityScore(),
                            affBefore[i], incident.getAffectedPeople()));
        }
        return openIncidents;
    }

    public SimulationTickReport advanceHours(String userId, int hours) {
        if (hours < 1 || hours > 24) {
            throw new ValidationException("Durasi simulasi harus antara 1 hingga 24 jam.");
        }
        List<AbstractDisasterIncident> openIncidents = listOpenIncidents(userId);
        if (openIncidents.isEmpty()) {
            return new SimulationTickReport(hours, 0, 0.0, 0.0, 0, 0, List.of());
        }

        List<ResponseUnit> userUnits = unitRepository.findByUserId(userId);
        double[] sevBefore = new double[openIncidents.size()];
        int[] affBefore = new int[openIncidents.size()];
        double sumSevBefore = 0.0;
        int sumAffBefore = 0;

        for (int i = 0; i < openIncidents.size(); i++) {
            AbstractDisasterIncident inc = openIncidents.get(i);
            sevBefore[i] = inc.getSeverityScore();
            affBefore[i] = inc.getAffectedPeople();
            sumSevBefore += sevBefore[i];
            sumAffBefore += affBefore[i];
        }

        for (int i = 0; i < openIncidents.size(); i++) {
            AbstractDisasterIncident inc = openIncidents.get(i);
            List<ResponseUnit> deployed = deployedUnitsFor(inc, userUnits);
            for (int tick = 0; tick < hours; tick++) {
                simulateSingleTick(inc, deployed);
            }
        }
        incidentRepository.saveAll(openIncidents);

        double sumSevAfter = 0.0;
        int sumAffAfter = 0;
        List<String> summaries = new ArrayList<>(openIncidents.size());
        for (int i = 0; i < openIncidents.size(); i++) {
            AbstractDisasterIncident inc = openIncidents.get(i);
            int unitCount = deployedUnitsFor(inc, userUnits).size();
            sumSevAfter += inc.getSeverityScore();
            sumAffAfter += inc.getAffectedPeople();
            String summaryLine = String.format(Locale.US,
                    "%s: bahaya %.2f -> %.2f, korban %d -> %d (%d unit aktif)",
                    inc.getTitle(), sevBefore[i], inc.getSeverityScore(),
                    affBefore[i], inc.getAffectedPeople(), unitCount);
            summaries.add(summaryLine);
            recordEvent(inc.getId(), userId, IncidentEventType.SIMULATION_ADVANCED,
                    "Simulasi +" + hours + " jam: " + summaryLine);
        }

        double avgBefore = Math.round((sumSevBefore / openIncidents.size()) * 100.0) / 100.0;
        double avgAfter = Math.round((sumSevAfter / openIncidents.size()) * 100.0) / 100.0;
        return new SimulationTickReport(
                hours, openIncidents.size(), avgBefore, avgAfter, sumAffBefore, sumAffAfter, summaries
        );
    }

    @SuppressWarnings("unchecked")
    private <T extends AbstractDisasterIncident> T saveCreatedIncident(String userId, T incident) {
        T saved = (T) incidentRepository.save(incident);
        recordEvent(saved.getId(), userId, IncidentEventType.INCIDENT_CREATED,
                "Insiden " + saved.getIncidentType().getLabel().toLowerCase(Locale.ROOT)
                        + " dicatat: " + saved.getTitle() + " (" + saved.getLocation() + ").");
        return saved;
    }

    @SuppressWarnings("unchecked")
    private <T extends AbstractDisasterIncident> T saveUpdatedIncident(String userId, T incident) {
        T saved = (T) incidentRepository.save(incident);
        recordEvent(saved.getId(), userId, IncidentEventType.INCIDENT_UPDATED,
                "Data insiden diperbarui: " + saved.getTitle()
                        + " (" + saved.getAffectedPeople() + " warga terdampak).");
        return saved;
    }

    private void deleteSingleOwnedIncident(AbstractDisasterIncident incident, String userId) {
        recallAssignedUnits(incident.getId(), userId, false);
        eventRepository.deleteByIncidentId(incident.getId());
        incidentRepository.deleteById(incident.getId());
    }

    private IncidentEvent recordEvent(String incidentId, String actorUserId,
                                      IncidentEventType type, String summary) {
        List<IncidentEvent> existing = eventRepository.findByIncidentId(incidentId);
        long nowMillis = System.currentTimeMillis();
        Instant occurredAt = existing.isEmpty()
                ? Instant.ofEpochMilli(nowMillis)
                : Instant.ofEpochMilli(Math.max(nowMillis, existing.getFirst().getOccurredAt().toEpochMilli() + 1L));
        return eventRepository.save(new IncidentEvent(
                UUID.randomUUID().toString(), incidentId, actorUserId, type, summary, occurredAt));
    }

    private List<AbstractDisasterIncident> listOpenIncidents(String userId) {
        return listUserIncidents(userId, IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST)
                .stream()
                .filter(AbstractDisasterIncident::isOpen)
                .toList();
    }

    private static List<ResponseUnit> deployedUnitsFor(AbstractDisasterIncident incident, List<ResponseUnit> userUnits) {
        return userUnits.stream()
                .filter(u -> u.getStatus() == UnitStatus.DEPLOYED
                        && incident.getId().equals(u.getAssignedIncidentId()))
                .toList();
    }

    private static void simulateSingleTick(AbstractDisasterIncident incident, List<ResponseUnit> deployedUnits) {
        boolean hasLogistics = deployedUnits.stream().anyMatch(u -> u instanceof LogisticsConvoy);
        int previousAffected = incident.getAffectedPeople();
        double scoreBefore = incident.getSeverityScore();
        double baseIndexBefore = incident.calculateSeverityIndex();
        incident.simulateHourlyProgression();
        double naturalDelta = Math.max(0.0, incident.calculateSeverityIndex() - baseIndexBefore);
        incident.adjustSeverityTo(scoreBefore + naturalDelta);
        if (hasLogistics && incident.getAffectedPeople() > previousAffected) {
            incident.reduceAffectedPeople(incident.getAffectedPeople() - previousAffected);
        }
        for (ResponseUnit unit : deployedUnits) {
            unit.applyReliefEffect(incident);
        }
    }

    private AbstractDisasterIncident requireOwnedIncident(String userId, String incidentId) {
        AbstractDisasterIncident incident = getIncidentById(incidentId);
        if (!incident.getUserId().equals(userId)) {
            throw new ValidationException("Anda tidak memiliki akses ke insiden ini.");
        }
        return incident;
    }

    private void recallAssignedUnits(String incidentId, String actorUserId, boolean recordRecallEvents) {
        List<ResponseUnit> assigned = unitRepository.findByAssignedIncidentId(incidentId);
        if (!assigned.isEmpty()) {
            assigned.forEach(ResponseUnit::recall);
            unitRepository.saveAll(assigned);
            if (recordRecallEvents) {
                for (ResponseUnit unit : assigned) {
                    recordEvent(incidentId, actorUserId, IncidentEventType.UNIT_RECALLED,
                            "Unit " + unit.getUnitName() + " ditarik otomatis karena insiden selesai.");
                }
            }
        }
    }
}

