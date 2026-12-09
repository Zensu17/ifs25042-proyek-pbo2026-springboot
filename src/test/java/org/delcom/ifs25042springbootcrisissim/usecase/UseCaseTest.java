package org.delcom.ifs25042springbootcrisissim.usecase;

import org.delcom.ifs25042springbootcrisissim.adapter.ai.InMemoryCrisisAiService;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.ResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.UserRepository;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentDetails;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentHazardMetrics;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.Role;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SimulationTickReport;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.PasswordHasher;
import org.delcom.ifs25042springbootcrisissim.domain.exception.EntityNotFoundException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.ICrisisAiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseCaseTest {

    private UserRepository userRepository;
    private IncidentRepository incidentRepository;
    private ResponseUnitRepository unitRepository;
        private IncidentEventRepository incidentEventRepository;
    private AuthUseCase authUseCase;
    private UserUseCase userUseCase;
    private CrisisUseCase crisisUseCase;
    private DeploymentUseCase deploymentUseCase;
    private CrisisAiUseCase crisisAiUseCase;

    private static String legacySha256Hash(String password) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new AssertionError(ex);
        }
    }

    @BeforeEach
    void setup() {
        userRepository = new UserRepository();
        incidentRepository = new IncidentRepository();
        unitRepository = new ResponseUnitRepository();
        incidentEventRepository = new IncidentEventRepository();
        authUseCase = new AuthUseCase(userRepository);
        userUseCase = new UserUseCase(userRepository);
        crisisUseCase = new CrisisUseCase(incidentRepository, unitRepository, incidentEventRepository);
        deploymentUseCase = new DeploymentUseCase(unitRepository, incidentRepository, incidentEventRepository);
        crisisAiUseCase = new CrisisAiUseCase(new InMemoryCrisisAiService(), incidentRepository, unitRepository, deploymentUseCase);
    }

    @Test
    void authAndUserUseCaseFullFlows() {
        User admin = authUseCase.seedRootAdmin("admin", "admin123");
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(admin.getId(), authUseCase.seedRootAdmin("ADMIN", "other").getId());

        User op = authUseCase.register("op01", "Operator Satu", "pass1234");
        assertEquals(Role.USER, op.getRole());
        assertEquals(op.getId(), authUseCase.login("OP01", "pass1234").getId());

        assertThrows(ValidationException.class, () -> authUseCase.login(null, "pass"));
        assertThrows(ValidationException.class, () -> authUseCase.login(" ", "pass"));
        assertThrows(ValidationException.class, () -> authUseCase.login("op01", null));
        assertThrows(ValidationException.class, () -> authUseCase.login("op01", " "));
        assertThrows(ValidationException.class, () -> authUseCase.login("unknown", "pass"));
        assertThrows(ValidationException.class, () -> authUseCase.login("op01", "wrongpass"));

        assertThrows(ValidationException.class, () -> authUseCase.register(null, "N", "pass1"));
        assertThrows(ValidationException.class, () -> authUseCase.register(" ", "N", "pass1"));
        assertThrows(ValidationException.class, () -> authUseCase.register("newuser", "N", null));
        assertThrows(ValidationException.class, () -> authUseCase.register("newuser", "N", "123"));
        assertThrows(ValidationException.class, () -> authUseCase.register("newuser", "N", "1234567"));
        assertThrows(ValidationException.class, () -> authUseCase.register("op01", "Dup", "pass1234"));

        assertThrows(EntityNotFoundException.class, () -> userUseCase.getById("missing"));

        User updated = userUseCase.updateProfile(op.getId(), "Operator Update", "/uploads/avatars/p.png");
        assertEquals("Operator Update", updated.getFullName());
        assertEquals("/uploads/avatars/p.png", updated.getAvatarPath());
        User keptAvatar = userUseCase.updateProfile(op.getId(), "Operator Keep", null);
        assertEquals("/uploads/avatars/p.png", keptAvatar.getAvatarPath());

        assertThrows(ValidationException.class, () -> userUseCase.changePassword(op.getId(), "wrong", "newpass"));
        assertThrows(ValidationException.class, () -> userUseCase.changePassword(op.getId(), "pass1234", null));
        assertThrows(ValidationException.class, () -> userUseCase.changePassword(op.getId(), "pass1234", "1234567"));
        assertThrows(ValidationException.class, () -> userUseCase.changePassword(op.getId(), "pass1234", "12"));
        userUseCase.changePassword(op.getId(), "pass1234", "newpass123");
        assertEquals(op.getId(), authUseCase.login("op01", "newpass123").getId());

        assertEquals(2, userUseCase.listAllUsers(admin).size());
        assertThrows(ValidationException.class, () -> userUseCase.listAllUsers(null));
        assertThrows(ValidationException.class, () -> userUseCase.listAllUsers(op));

        User cleared = userUseCase.clearAvatar(op.getId());
        assertNull(cleared.getAvatarPath());

        User admin2 = userRepository.save(new User("admin2", "Admin Dua", op.getPasswordHash(), Role.ADMIN));
        assertThrows(ValidationException.class, () -> userUseCase.deleteUser(null, op.getId()));
        assertThrows(ValidationException.class, () -> userUseCase.deleteUser(op, admin.getId()));
        assertThrows(ValidationException.class, () -> userUseCase.deleteUser(admin, null));
        assertThrows(ValidationException.class, () -> userUseCase.deleteUser(admin, "  "));
        assertThrows(ValidationException.class, () -> userUseCase.deleteUser(admin, admin.getId()));
        assertThrows(EntityNotFoundException.class, () -> userUseCase.deleteUser(admin, "missing-user"));
        assertThrows(ValidationException.class, () -> userUseCase.deleteUser(admin, admin2.getId()));

        User deletedUser = userUseCase.deleteUser(admin, op.getId());
        assertEquals(op.getId(), deletedUser.getId());
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getById(op.getId()));
    }

        @Test
        void successfulLoginUpgradesLegacySha256PasswordHash() {
                String oldHash = legacySha256Hash("legacyPass123");
                User legacyUser = userRepository.save(new User("legacy01", "Legacy User", oldHash, Role.USER));

                User loggedIn = authUseCase.login("legacy01", "legacyPass123");

                assertEquals(legacyUser.getId(), loggedIn.getId());
                assertNotEquals(oldHash, loggedIn.getPasswordHash());
                assertTrue(loggedIn.getPasswordHash().startsWith("pbkdf2$"));
                assertTrue(PasswordHasher.verify("legacyPass123", loggedIn.getPasswordHash()));
                assertEquals(loggedIn.getPasswordHash(), userRepository.findById(legacyUser.getId())
                                .orElseThrow().getPasswordHash());
        }

    @Test
    void crisisUseCaseCrudOwnershipStatusSimulationAndAdminRead() {
        User admin = authUseCase.seedRootAdmin("admin", "admin123");
        User u1 = authUseCase.register("user1", "User 1", "pass1234");
        User u2 = authUseCase.register("user2", "User 2", "pass1234");

        FloodIncident flood = crisisUseCase.reportFlood(u1.getId(), new IncidentDetails("Banjir", "D", "L", 100, "/f.png"), 150, 10);
        EarthquakeIncident quake = crisisUseCase.reportEarthquake(u1.getId(), new IncidentDetails("Gempa", "D", "L", 200, null), 6.2, 12);
        WildfireIncident fire = crisisUseCase.reportWildfire(u1.getId(), new IncidentDetails("Api", "D", "L", 50, null), 30, 6);

        crisisUseCase.updateFlood(u1.getId(), flood.getId(), new IncidentDetails("Banjir 2", "D2", "L2", 120, null), 180, 15);
        crisisUseCase.updateFlood(u1.getId(), flood.getId(), new IncidentDetails("Banjir 3", "D3", "L3", 130, "/f2.png"), 190, 16);
        crisisUseCase.updateEarthquake(u1.getId(), quake.getId(), new IncidentDetails("Gempa 2", "D2", "L2", 210, "/q.png"), 6.5, 10);
        crisisUseCase.updateEarthquake(u1.getId(), quake.getId(), new IncidentDetails("Gempa 3", "D3", "L3", 210, null), 6.5, 10);
        crisisUseCase.updateWildfire(u1.getId(), fire.getId(), new IncidentDetails("Api 2", "D2", "L2", 60, "/w.png"), 35, 8);
        crisisUseCase.updateWildfire(u1.getId(), fire.getId(), new IncidentDetails("Api 3", "D3", "L3", 60, null), 35, 8);

        IncidentDetails invalidUpdate = new IncidentDetails("T", "D", "L", 1, null);
        assertThrows(ValidationException.class, () -> crisisUseCase.updateFlood(
                u1.getId(), quake.getId(), invalidUpdate, 1, 1));
        assertThrows(ValidationException.class, () -> crisisUseCase.updateEarthquake(
                u1.getId(), flood.getId(), invalidUpdate, 5, 5));
        assertThrows(ValidationException.class, () -> crisisUseCase.updateWildfire(
                u1.getId(), flood.getId(), invalidUpdate, 5, 5));
        assertThrows(ValidationException.class, () -> crisisUseCase.updateStatus(
                u2.getId(), flood.getId(), IncidentStatus.ACTIVE));
        assertThrows(ValidationException.class, () -> crisisUseCase.updateStatus(
                u1.getId(), flood.getId(), null));
        assertThrows(ValidationException.class, () -> crisisUseCase.updateStatus(
                u1.getId(), flood.getId(), IncidentStatus.REPORTED));

        // Deploy logistics to quake so aftershock escalation is held during advanceOneHour
        // Also add a STANDBY unit and deploy logistics to flood (flood doesn't raise affectedPeople)
        ResponseUnit logUnit = deploymentUseCase.createUnit(u1.getId(), UnitType.LOGISTICS, "Log-1", 10);
        ResponseUnit logFlood = deploymentUseCase.createUnit(u1.getId(), UnitType.LOGISTICS, "Log-Flood", 5);
        ResponseUnit sarUnit = deploymentUseCase.createUnit(u1.getId(), UnitType.SAR, "SAR-1", 10);
        deploymentUseCase.createUnit(u1.getId(), UnitType.MEDICAL, "Med-Standby", 5);
        deploymentUseCase.deployUnit(u1.getId(), logUnit.getId(), quake.getId());
        deploymentUseCase.deployUnit(u1.getId(), logFlood.getId(), flood.getId());
        deploymentUseCase.deployUnit(u1.getId(), sarUnit.getId(), flood.getId());

        // Exercise explicit ACTIVE status transition and CONTAINED status transition
        crisisUseCase.updateStatus(u1.getId(), flood.getId(), IncidentStatus.ACTIVE);
        crisisUseCase.updateStatus(u1.getId(), fire.getId(), IncidentStatus.CONTAINED);

        int quakeAffectedBefore = crisisUseCase.getIncidentById(quake.getId()).getAffectedPeople();
        List<AbstractDisasterIncident> progressed = crisisUseCase.advanceOneHour(u1.getId());
        assertEquals(2, progressed.size());
        assertEquals(quakeAffectedBefore, crisisUseCase.getIncidentById(quake.getId()).getAffectedPeople());

        // Also test advanceOneHour on earthquake WITHOUT logistics convoy so affectedPeople escalates
        EarthquakeIncident quakeNoLog = crisisUseCase.reportEarthquake(u2.getId(), new IncidentDetails("Gempa U2", "D", "L", 100, null), 6.0, 10);
        // Deploy a non-logistics unit on quakeNoLog to cover the branch where deployedUnits is non-empty without LogisticsConvoy
        ResponseUnit medU2 = deploymentUseCase.createUnit(u2.getId(), UnitType.MEDICAL, "Med-U2", 1);
        deploymentUseCase.deployUnit(u2.getId(), medU2.getId(), quakeNoLog.getId());
        crisisUseCase.advanceOneHour(u2.getId());

        // Resolving flood recalls assigned SAR unit
        crisisUseCase.updateStatus(u1.getId(), flood.getId(), IncidentStatus.RESOLVED);
        assertEquals(UnitStatus.STANDBY, unitRepository.findById(sarUnit.getId()).orElseThrow().getStatus());

        // Advance one hour when no open incidents exist
        crisisUseCase.updateStatus(u1.getId(), quake.getId(), IncidentStatus.RESOLVED);
        assertTrue(crisisUseCase.advanceOneHour(u1.getId()).isEmpty());
        assertEquals(0, crisisUseCase.advanceHours(u1.getId(), 3).getIncidentsProcessed());
        assertThrows(ValidationException.class, () -> crisisUseCase.advanceHours(u1.getId(), 0));
        assertThrows(ValidationException.class, () -> crisisUseCase.advanceHours(u1.getId(), 25));

        FloodIncident multiFlood = crisisUseCase.reportFlood(u1.getId(), new IncidentDetails("Banjir Multi", "D", "L", 80, null), 120, 12);
        SimulationTickReport multiReport = crisisUseCase.advanceHours(u1.getId(), 3);
        assertEquals(3, multiReport.getHoursSimulated());
        assertEquals(1, multiReport.getIncidentsProcessed());
        assertEquals(1, multiReport.getIncidentSummaries().size());
        assertTrue(multiReport.getAverageSeverityAfter() >= multiReport.getAverageSeverityBefore());
        assertNotNull(multiFlood.getId());

        // Verify cumulative multi-hour mitigation on Earthquake + SAR and Flood + SAR
        User multiUser = authUseCase.register("multiop", "Multi Op", "pass1234");
        EarthquakeIncident multiQuake = crisisUseCase.reportEarthquake(
                multiUser.getId(), new IncidentDetails("Gempa Multi", "D", "L", 100, null), 6.0, 10.0);
        ResponseUnit multiSarQuake = deploymentUseCase.createUnit(multiUser.getId(), UnitType.SAR, "SAR-MultiQ", 10);
        deploymentUseCase.deployUnit(multiUser.getId(), multiSarQuake.getId(), multiQuake.getId());
        double quakeStart = multiQuake.getSeverityScore();
        crisisUseCase.advanceHours(multiUser.getId(), 1);
        double quakeAfterOne = crisisUseCase.getIncidentById(multiQuake.getId()).getSeverityScore();
        crisisUseCase.advanceHours(multiUser.getId(), 2);
        double quakeAfterThree = crisisUseCase.getIncidentById(multiQuake.getId()).getSeverityScore();
        assertTrue(quakeAfterOne < quakeStart);
        assertTrue(quakeAfterThree < quakeAfterOne);

        FloodIncident mitigatedFlood = crisisUseCase.reportFlood(
                multiUser.getId(), new IncidentDetails("Banjir Mitigasi", "D", "L", 80, null), 150.0, 20.0);
        ResponseUnit multiSarFlood = deploymentUseCase.createUnit(multiUser.getId(), UnitType.SAR, "SAR-MultiF", 10);
        deploymentUseCase.deployUnit(multiUser.getId(), multiSarFlood.getId(), mitigatedFlood.getId());
        SimulationTickReport mitigatedReport = crisisUseCase.advanceHours(multiUser.getId(), 3);
        assertTrue(mitigatedReport.getAverageSeverityAfter() < mitigatedReport.getAverageSeverityBefore());
        crisisUseCase.deleteAllUserIncidents(multiUser.getId());

        assertEquals(4, crisisUseCase.listUserIncidents(u1.getId(), null, null, null).size());
        assertEquals(4, crisisUseCase.listIncidentsForAdmin(admin, u1.getId(),
                IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST).size());
        assertThrows(ValidationException.class, () -> crisisUseCase.listIncidentsForAdmin(
                null, u1.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST));
        assertThrows(ValidationException.class, () -> crisisUseCase.listIncidentsForAdmin(
                u2, u1.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST));

        crisisUseCase.deleteIncident(u1.getId(), fire.getId());
        assertThrows(EntityNotFoundException.class, () -> crisisUseCase.getIncidentById(fire.getId()));

        assertThrows(ValidationException.class, () -> crisisUseCase.deleteIncidents(u1.getId(), null));
        assertThrows(ValidationException.class, () -> crisisUseCase.deleteIncidents(u1.getId(), List.of()));
        List<AbstractDisasterIncident> batchDeleted = crisisUseCase.deleteIncidents(u1.getId(), List.of(flood.getId()));
        assertEquals(1, batchDeleted.size());
        assertThrows(EntityNotFoundException.class, () -> crisisUseCase.getIncidentById(flood.getId()));

        ResponseUnit extraDeployed = deploymentUseCase.createUnit(u1.getId(), UnitType.SAR, "SAR-Extra", 3);
        deploymentUseCase.deployUnit(u1.getId(), extraDeployed.getId(), multiFlood.getId());
        List<AbstractDisasterIncident> clearedAll = crisisUseCase.deleteAllUserIncidents(u1.getId());
        assertEquals(2, clearedAll.size());
        assertEquals(UnitStatus.STANDBY, unitRepository.findById(extraDeployed.getId()).orElseThrow().getStatus());
        assertTrue(crisisUseCase.deleteAllUserIncidents(u1.getId()).isEmpty());
    }

    @Test
    void incidentHistoryTracksOperationsAndEnforcesOwnershipAndAdminReadOnly() {
        User admin = authUseCase.seedRootAdmin("historyadmin", "admin123");
        User owner = authUseCase.register("historyowner", "Operator Pemilik", "operator123");
        User other = authUseCase.register("historyother", "Operator Lain", "operator123");
        FloodIncident incident = crisisUseCase.reportFlood(
                owner.getId(), new IncidentDetails("Banjir Riwayat", "Air naik", "Balige", 12, null), 120, 4);

        ResponseUnit unit = deploymentUseCase.createUnit(owner.getId(), UnitType.SAR, "SAR Riwayat", 8);
        deploymentUseCase.deployUnit(owner.getId(), unit.getId(), incident.getId());
        crisisUseCase.advanceHours(owner.getId(), 2);
        crisisUseCase.addIncidentNote(owner.getId(), incident.getId(), "Evakuasi sisi utara selesai.");

        List<IncidentEvent> events = crisisUseCase.listIncidentEvents(owner.getId(), incident.getId());
        assertTrue(events.getFirst().getType() == IncidentEventType.OPERATOR_NOTE);
        assertTrue(events.stream().anyMatch(event -> event.getType() == IncidentEventType.INCIDENT_CREATED));
        assertTrue(events.stream().anyMatch(event -> event.getType() == IncidentEventType.UNIT_ASSIGNED));
        assertTrue(events.stream().anyMatch(event -> event.getType() == IncidentEventType.SIMULATION_ADVANCED));
        assertEquals(events, crisisUseCase.listIncidentEventsForAdmin(admin, incident.getId()));

        assertThrows(ValidationException.class, () -> crisisUseCase.listIncidentEvents(other.getId(), incident.getId()));
        assertThrows(ValidationException.class, () -> crisisUseCase.addIncidentNote(other.getId(), incident.getId(), "Catatan asing"));
        assertThrows(ValidationException.class, () -> crisisUseCase.listIncidentEventsForAdmin(null, incident.getId()));
        assertThrows(ValidationException.class, () -> crisisUseCase.listIncidentEventsForAdmin(owner, incident.getId()));
        assertThrows(ValidationException.class, () -> crisisUseCase.addIncidentNote(owner.getId(), incident.getId(), null));
        assertThrows(ValidationException.class, () -> crisisUseCase.addIncidentNote(owner.getId(), incident.getId(), " "));
        assertThrows(ValidationException.class, () -> crisisUseCase.addIncidentNote(owner.getId(), incident.getId(), "x".repeat(501)));

        deploymentUseCase.recallUnit(owner.getId(), unit.getId());
        int countAfterRecall = crisisUseCase.listIncidentEvents(owner.getId(), incident.getId()).size();
        deploymentUseCase.recallUnit(owner.getId(), unit.getId());
        assertEquals(countAfterRecall, crisisUseCase.listIncidentEvents(owner.getId(), incident.getId()).size());
        assertTrue(crisisUseCase.listIncidentEvents(owner.getId(), incident.getId()).stream()
                .anyMatch(event -> event.getType() == IncidentEventType.UNIT_RECALLED));
        crisisUseCase.deleteIncident(owner.getId(), incident.getId());
        assertTrue(incidentEventRepository.findByIncidentId(incident.getId()).isEmpty());
    }

    @Test
    void deploymentUseCaseValidationAndOperations() {
        User admin = authUseCase.seedRootAdmin("admin", "admin123");
        User u1 = authUseCase.register("depuser1", "U1", "pass1234");
        User u2 = authUseCase.register("depuser2", "U2", "pass1234");

        assertThrows(ValidationException.class, () -> deploymentUseCase.createUnit(u1.getId(), null, "X", 5));
        ResponseUnit med = deploymentUseCase.createUnit(u1.getId(), UnitType.MEDICAL, "Med-1", 5);
        ResponseUnit sar = deploymentUseCase.createUnit(u1.getId(), UnitType.SAR, "SAR-1", 5);
        ResponseUnit log = deploymentUseCase.createUnit(u1.getId(), UnitType.LOGISTICS, "Log-1", 5);

        deploymentUseCase.updateUnit(u1.getId(), med.getId(), "Med-1-Updated", 12);
        assertEquals("Med-1-Updated", unitRepository.findById(med.getId()).orElseThrow().getUnitName());

        FloodIncident inc1 = crisisUseCase.reportFlood(u1.getId(), new IncidentDetails("B1", "D", "L", 10, null), 100, 5);
        FloodIncident inc2 = crisisUseCase.reportFlood(u2.getId(), new IncidentDetails("B2", "D", "L", 10, null), 100, 5);

        assertThrows(EntityNotFoundException.class, () -> deploymentUseCase.deployUnit(u1.getId(), "missing", inc1.getId()));
        assertThrows(ValidationException.class, () -> deploymentUseCase.deployUnit(u2.getId(), med.getId(), inc1.getId()));
        assertThrows(EntityNotFoundException.class, () -> deploymentUseCase.deployUnit(u1.getId(), med.getId(), "missing-inc"));
        assertThrows(ValidationException.class, () -> deploymentUseCase.deployUnit(u1.getId(), med.getId(), inc2.getId()));

        // Deploy activates REPORTED -> ACTIVE; second deploy keeps already ACTIVE status
        deploymentUseCase.deployUnit(u1.getId(), med.getId(), inc1.getId());
        assertEquals(IncidentStatus.ACTIVE, crisisUseCase.getIncidentById(inc1.getId()).getStatus());
        deploymentUseCase.deployUnit(u1.getId(), sar.getId(), inc1.getId());

        assertThrows(ValidationException.class, () -> deploymentUseCase.deleteUnit(u1.getId(), med.getId()));
        deploymentUseCase.recallUnit(u1.getId(), med.getId());
        assertNull(unitRepository.findById(med.getId()).orElseThrow().getAssignedIncidentId());

        deploymentUseCase.setMaintenance(u1.getId(), med.getId());
        assertEquals(UnitStatus.MAINTENANCE, unitRepository.findById(med.getId()).orElseThrow().getStatus());
        deploymentUseCase.markStandby(u1.getId(), med.getId());
        assertEquals(UnitStatus.STANDBY, unitRepository.findById(med.getId()).orElseThrow().getStatus());

        crisisUseCase.updateStatus(u1.getId(), inc1.getId(), IncidentStatus.CONTAINED);
        assertThrows(ValidationException.class, () -> deploymentUseCase.deployUnit(u1.getId(), log.getId(), inc1.getId()));

        deploymentUseCase.deleteUnit(u1.getId(), log.getId());
        assertEquals(2, deploymentUseCase.listUserUnits(u1.getId()).size());
        assertEquals(2, deploymentUseCase.listUnitsForAdmin(admin, u1.getId()).size());
        assertThrows(ValidationException.class, () -> deploymentUseCase.listUnitsForAdmin(null, u1.getId()));
        assertThrows(ValidationException.class, () -> deploymentUseCase.listUnitsForAdmin(u2, u1.getId()));

        // Force delete, bulk delete, recall all, and delete all unit operations
        FloodIncident openInc = crisisUseCase.reportFlood(u1.getId(), new IncidentDetails("Banjir Baru", "D", "L", 10, null), 100, 5);
        ResponseUnit forceStandby = deploymentUseCase.createUnit(u1.getId(), UnitType.MEDICAL, "Med-Force-Idle", 5);
        ResponseUnit forceBusy = deploymentUseCase.createUnit(u1.getId(), UnitType.SAR, "SAR-Force-Busy", 5);
        deploymentUseCase.deployUnit(u1.getId(), forceBusy.getId(), openInc.getId());
        deploymentUseCase.forceDeleteUnit(u1.getId(), forceStandby.getId());
        deploymentUseCase.forceDeleteUnit(u1.getId(), forceBusy.getId());

        assertThrows(ValidationException.class, () -> deploymentUseCase.deleteUnits(u1.getId(), null, false));
        assertThrows(ValidationException.class, () -> deploymentUseCase.deleteUnits(u1.getId(), List.of(), true));

        ResponseUnit bulkIdle = deploymentUseCase.createUnit(u1.getId(), UnitType.LOGISTICS, "Bulk-Idle", 4);
        ResponseUnit bulkBusy = deploymentUseCase.createUnit(u1.getId(), UnitType.MEDICAL, "Bulk-Busy", 4);
        deploymentUseCase.deployUnit(u1.getId(), bulkBusy.getId(), openInc.getId());
        assertEquals(1, deploymentUseCase.deleteUnits(u1.getId(), List.of(bulkIdle.getId()), false));
        assertEquals(1, deploymentUseCase.deleteUnits(u1.getId(), List.of(bulkBusy.getId()), true));

        assertEquals(1, deploymentUseCase.recallAllUserUnits(u1.getId())); // recalls sar deployed on inc1
        assertEquals(0, deploymentUseCase.recallAllUserUnits(u1.getId()));

        deploymentUseCase.deployUnit(u1.getId(), med.getId(), openInc.getId());
        assertEquals(2, deploymentUseCase.deleteAllUserUnits(u1.getId()));
        assertEquals(0, deploymentUseCase.deleteAllUserUnits(u1.getId()));
    }

    @Test
    void crisisAiUseCasePreviewSaveAndTacticalPlan() {
        User u1 = authUseCase.register("aiuser", "AI User", "pass1234");

        assertThrows(ValidationException.class, () -> crisisAiUseCase.generatePreview(null));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.generatePreview("  "));
        List<AiGeneratedIncident> preview = crisisAiUseCase.generatePreview("banjir dan gempa di Toba");
        assertEquals(2, preview.size());

        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedIncidents(null, preview));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedIncidents(" ", preview));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedIncidents(u1.getId(), null));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedIncidents(u1.getId(), List.of()));
        List<AiGeneratedIncident> tooMany = IntStream.range(0, 11)
                .mapToObj(i -> new AiGeneratedIncident(IncidentType.FLOOD, "T" + i, "D", "L", 1,
                        new IncidentHazardMetrics(10, 1, 1, 1, 0, 0)))
                .toList();
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedIncidents(u1.getId(), tooMany));

        assertThrows(ValidationException.class, () -> crisisAiUseCase.generateTacticalPlan(u1.getId()));
        List<AbstractDisasterIncident> saved = crisisAiUseCase.saveGeneratedIncidents(u1.getId(), preview);
        assertEquals(2, saved.size());
        assertThrows(ValidationException.class, () -> crisisAiUseCase.generateTacticalPlan(u1.getId()));

        ResponseUnit sar = deploymentUseCase.createUnit(u1.getId(), UnitType.SAR, "SAR-AI", 5);
        ResponseUnit med = deploymentUseCase.createUnit(u1.getId(), UnitType.MEDICAL, "Med-AI", 5);

        AiTacticalPlan plan = crisisAiUseCase.generateTacticalPlan(u1.getId());
        assertEquals(2, plan.getRecommendations().size());

        assertThrows(ValidationException.class, () -> crisisAiUseCase.executeTacticalPlan(u1.getId(), null));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.executeTacticalPlan(
                u1.getId(), new AiTacticalPlan("none", List.of())));

        List<ResponseUnit> deployed = crisisAiUseCase.executeTacticalPlan(u1.getId(), plan);
        assertEquals(2, deployed.size());
        assertTrue(deployed.stream().allMatch(u -> u.getStatus() == UnitStatus.DEPLOYED));

        // Verify filtering of invalid/duplicate recommendations from AI service
        FloodIncident extraInc = crisisUseCase.reportFlood(u1.getId(), new IncidentDetails("Extra", "D", "L", 5, null), 50, 2);
        ResponseUnit log = deploymentUseCase.createUnit(u1.getId(), UnitType.LOGISTICS, "Log-AI", 4);
        ICrisisAiService customAi = new ICrisisAiService() {
            @Override
            public List<AiGeneratedIncident> generateIncidents(String prompt) {
                return List.of();
            }

            @Override
            public List<AiGeneratedUnit> generateUnits(String prompt) {
                return List.of();
            }

            @Override
            public AiCrisisScenario generateFullScenario(String prompt) {
                return new AiCrisisScenario("S", "B", List.of(), List.of());
            }

            @Override
            public AiTacticalPlan recommendDeployments(List<AbstractDisasterIncident> activeIncidents,
                                                       List<ResponseUnit> standbyUnits) {
                return new AiTacticalPlan("Ringkasan", List.of(
                        new AiTacticalPlan.Recommendation("unknown-unit", "", extraInc.getId(), "", "bad unit"),
                        new AiTacticalPlan.Recommendation(log.getId(), "", "unknown-inc", "", "bad inc"),
                        new AiTacticalPlan.Recommendation(log.getId(), "", extraInc.getId(), "", "valid"),
                        new AiTacticalPlan.Recommendation(log.getId(), "", extraInc.getId(), "", "duplicate unit")
                ));
            }

            @Override
            public List<String> generateActionChecklist(AbstractDisasterIncident incident) {
                return List.of("Langkah 1");
            }
        };
        CrisisAiUseCase filteringUseCase = new CrisisAiUseCase(customAi, incidentRepository, unitRepository, deploymentUseCase);
        AiTacticalPlan filtered = filteringUseCase.generateTacticalPlan(u1.getId());
        assertEquals(1, filtered.getRecommendations().size());
        assertEquals(log.getId(), filtered.getRecommendations().getFirst().unitId());
        assertFalse(sar.getId().equals(log.getId()));
        assertFalse(med.getId().equals(log.getId()));

        // Unit & Full-Scenario AI Preview/Save flows
        assertThrows(ValidationException.class, () -> crisisAiUseCase.generateUnitPreview(null));
        List<AiGeneratedUnit> unitPreview = crisisAiUseCase.generateUnitPreview("tim medis dan sar");
        assertEquals(2, unitPreview.size());

        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedUnits(null, unitPreview));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedUnits(u1.getId(), null));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedUnits(u1.getId(), List.of()));
        List<AiGeneratedUnit> tooManyUnits = IntStream.range(0, 11)
                .mapToObj(i -> new AiGeneratedUnit(UnitType.SAR, "U" + i, 5, "r"))
                .toList();
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveGeneratedUnits(u1.getId(), tooManyUnits));
        assertEquals(2, crisisAiUseCase.saveGeneratedUnits(u1.getId(), unitPreview).size());

        assertThrows(ValidationException.class, () -> crisisAiUseCase.generateFullScenarioPreview(" "));
        AiCrisisScenario fullScenario = crisisAiUseCase.generateFullScenarioPreview("banjir dan tim medis");
        assertEquals(1, fullScenario.getIncidents().size());
        assertEquals(1, fullScenario.getUnits().size());

        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveFullScenario(u1.getId(), null, null));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.saveFullScenario(u1.getId(), List.of(), List.of()));
        CrisisAiUseCase.SavedScenarioResult onlyInc = crisisAiUseCase.saveFullScenario(
                u1.getId(), fullScenario.getIncidents(), List.of());
        assertEquals(1, onlyInc.incidents().size());
        assertTrue(onlyInc.units().isEmpty());

        CrisisAiUseCase.SavedScenarioResult onlyUnits = crisisAiUseCase.saveFullScenario(
                u1.getId(), List.of(), fullScenario.getUnits());
        assertTrue(onlyUnits.incidents().isEmpty());
        assertEquals(1, onlyUnits.units().size());

        CrisisAiUseCase.SavedScenarioResult bothSaved = crisisAiUseCase.saveFullScenario(
                u1.getId(), fullScenario.getIncidents(), fullScenario.getUnits());
        assertEquals(1, bothSaved.incidents().size());
        assertEquals(1, bothSaved.units().size());

        User other = authUseCase.register("othersop", "Other", "pass1234");
        String incId = bothSaved.incidents().getFirst().getId();
        assertThrows(EntityNotFoundException.class, () -> crisisAiUseCase.generateActionChecklist(u1.getId(), "missing"));
        assertThrows(ValidationException.class, () -> crisisAiUseCase.generateActionChecklist(other.getId(), incId));
        assertFalse(crisisAiUseCase.generateActionChecklist(u1.getId(), incId).isEmpty());
    }
}
