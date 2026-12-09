package org.delcom.ifs25042springbootcrisissim.adapter;

import org.delcom.ifs25042springbootcrisissim.adapter.ai.InMemoryCrisisAiService;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisPresenter;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisReportExporter;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.InMemoryRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.ResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.UserRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.storage.FileStorage;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentDetails;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.LogisticsConvoy;
import org.delcom.ifs25042springbootcrisissim.domain.entity.MedicalTeam;
import org.delcom.ifs25042springbootcrisissim.domain.entity.Role;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SearchAndRescueUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdapterTest {

    @Test
    void inMemoryIncidentEventRepositoryFiltersOrdersAndDeletesByIncident() {
    IncidentEventRepository repository = new IncidentEventRepository();
    Instant older = Instant.parse("2026-12-08T10:00:00Z");
    Instant newer = Instant.parse("2026-12-08T11:00:00Z");
    repository.save(new IncidentEvent("event-1", "incident-1", "user-1",
        IncidentEventType.INCIDENT_CREATED, "Insiden dicatat", older));
    repository.save(new IncidentEvent("event-2", "incident-1", "user-1",
        IncidentEventType.STATUS_CHANGED, "Status diperbarui", newer));
    repository.save(new IncidentEvent("event-3", "incident-2", "user-1",
        IncidentEventType.INCIDENT_CREATED, "Insiden lain", newer));

    assertTrue(repository.findByIncidentId(null).isEmpty());
    assertTrue(repository.findByIncidentId(" ").isEmpty());
    assertEquals(2, repository.findByIncidentId("incident-1").size());
    assertEquals("Status diperbarui", repository.findByIncidentId("incident-1").getFirst().getSummary());
    repository.deleteByIncidentId("incident-1");
    assertTrue(repository.findByIncidentId("incident-1").isEmpty());
    assertEquals(1, repository.findAll().size());
    }

    @Test
    void inMemoryRepositoriesHandleCrudFilteringAndSorting() {
        InMemoryRepository<String, String> generic = new InMemoryRepository<>(s -> s);
        generic.save("a");
        assertTrue(generic.findById("a").isPresent());
        assertTrue(generic.findById(null).isEmpty());
        generic.deleteById(null);
        generic.deleteById("a");
        assertTrue(generic.findAll().isEmpty());

        UserRepository userRepo = new UserRepository();
        User u1 = userRepo.save(new User("user1", "User Satu", "h1", Role.USER));
        assertTrue(userRepo.findByUsername(null).isEmpty());
        assertTrue(userRepo.findByUsername(" ").isEmpty());
        assertTrue(userRepo.findByUsername("USER1").isPresent());
        assertTrue(userRepo.findByUsername("other").isEmpty());
        assertEquals(1, userRepo.findAll().size());

        IncidentRepository incRepo = new IncidentRepository();
        FloodIncident flood = new FloodIncident(u1.getId(), new IncidentDetails("Banjir", "D", "L", 10, null), 100, 10);
        FloodIncident floodOther = new FloodIncident("other-user", new IncidentDetails("Lain", "D", "L", 5, null), 50, 2);
        incRepo.saveAll(List.of(flood, floodOther));
        assertEquals(1, incRepo.findByUserId(
                u1.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST).size());

        ResponseUnitRepository unitRepo = new ResponseUnitRepository();
        MedicalTeam med = new MedicalTeam(u1.getId(), "Med", 5);
        med.deployTo(flood.getId());
        unitRepo.saveAll(List.of(med));
        assertEquals(1, unitRepo.findByUserId(u1.getId()).size());
        assertEquals(1, unitRepo.findByAssignedIncidentId(flood.getId()).size());
    }

    @Test
    void fileStorageValidatesStoresAndDeletesSafely(@TempDir Path tempDir) throws Exception {
        assertThrows(ValidationException.class, () -> new FileStorage(null));
        assertThrows(ValidationException.class, () -> new FileStorage(" "));

        FileStorage storage = new FileStorage(tempDir.toString());
        assertNotNull(storage.getUploadRoot());

        assertThrows(ValidationException.class, () -> storage.storeImage("avatars", "image/png", null));
        assertThrows(ValidationException.class, () -> storage.storeImage("avatars", "image/png", new byte[0]));
        assertThrows(ValidationException.class, () -> storage.storeImage(
                "avatars", "image/png", new byte[(int) FileStorage.MAX_FILE_SIZE_BYTES + 1]));
        assertThrows(ValidationException.class, () -> storage.storeImage("avatars", null, new byte[]{1, 2}));
        assertThrows(ValidationException.class, () -> storage.storeImage("avatars", "text/plain", new byte[]{1, 2}));
        assertThrows(ValidationException.class, () -> storage.storeImage(null, "image/png", new byte[]{1, 2}));
        assertThrows(ValidationException.class, () -> storage.storeImage("///", "image/png", new byte[]{1, 2}));

        String jpgPath = storage.storeImage("avatars", "image/jpeg", new byte[]{1, 2, 3});
        String pngPath = storage.storeImage("incidents", "image/png", new byte[]{4, 5, 6});
        String webpPath = storage.storeImage("incidents", "image/webp", new byte[]{7, 8, 9});
        assertTrue(jpgPath.endsWith(".jpg"));
        assertTrue(pngPath.endsWith(".png"));
        assertTrue(webpPath.endsWith(".webp"));

        storage.delete(null);
        storage.delete("/other/path.png");
        assertThrows(ValidationException.class, () -> storage.delete("/uploads/../../outside.png"));
        storage.delete(jpgPath);
        storage.delete(jpgPath); // deleting non-existent path is safe no-op

        // Trigger IOException on delete by creating a non-empty directory at target path
        Path nonEmptyDir = tempDir.resolve("dirfail");
        Files.createDirectories(nonEmptyDir.resolve("child"));
        assertThrows(DomainException.class, () -> storage.delete("/uploads/dirfail"));

        // Trigger IOException on storeImage when uploadRoot is an existing regular file
        Path fileAsRoot = tempDir.resolve("not-a-dir");
        Files.writeString(fileAsRoot, "x");
        FileStorage brokenStorage = new FileStorage(fileAsRoot.toString());
        assertThrows(DomainException.class, () -> brokenStorage.storeImage("avatars", "image/png", new byte[]{1}));
    }

    @Test
    void crisisPresenterFormatsSummaryBadgesAndParameters() {
        CrisisPresenter presenter = new CrisisPresenter();

        CrisisPresenter.DashboardSummary empty = presenter.summarize(List.of(), List.of());
        assertEquals(0L, empty.totalIncidents());
        assertEquals(0.0, empty.averageSeverity());

        FloodIncident flood = new FloodIncident("u1", new IncidentDetails("Banjir", "D", "L", 100, null), 300, 50);
        EarthquakeIncident quake = new EarthquakeIncident("u1", new IncidentDetails("Gempa", "D", "L", 50, null), 4.0, 10);
        WildfireIncident fire = new WildfireIncident("u1", new IncidentDetails("Api", "D", "L", 20, null), 10, 2);
        fire.contain();

        MedicalTeam med = new MedicalTeam("u1", "M1", 5);
        SearchAndRescueUnit sar = new SearchAndRescueUnit("u1", "S1", 5);
        sar.deployTo(flood.getId());
        LogisticsConvoy log = new LogisticsConvoy("u1", "L1", 5);
        log.setMaintenance();

        CrisisPresenter.DashboardSummary summary = presenter.summarize(
                List.of(flood, quake, fire), List.of(med, sar, log));
        assertEquals(3L, summary.totalIncidents());
        assertEquals(2L, summary.openIncidents());
        assertEquals(170L, summary.totalAffectedPeople());
        assertEquals(7.25, summary.averageSeverity());
        assertEquals(1L, summary.standbyUnits());
        assertEquals(1L, summary.deployedUnits());

        assertTrue(presenter.incidentFormulaSummary(IncidentType.FLOOD).contains("Tinggi Air"));
        assertTrue(presenter.incidentFormulaSummary(IncidentType.EARTHQUAKE).contains("Magnitudo"));
        assertTrue(presenter.incidentFormulaSummary(IncidentType.WILDFIRE).contains("Titik Api"));

        assertTrue(presenter.unitHourlyEffectSummary(med).contains("korban/jam"));
        assertTrue(presenter.unitHourlyEffectSummary(sar).contains("-1.30"));
        assertTrue(presenter.unitHourlyEffectSummary(log).contains("-0.70"));

        assertTrue(presenter.hourlyNetImpactSummary(flood, List.of()).contains("+0.42"));
        assertTrue(presenter.hourlyNetImpactSummary(flood, List.of(sar)).contains("-0.88"));
        assertTrue(presenter.hourlyNetImpactSummary(fire, List.of(sar, log)).contains("-0.95"));
        assertTrue(presenter.hourlyNetImpactSummary(quake, List.of(med)).contains("+10%/jam"));
        assertTrue(presenter.hourlyNetImpactSummary(quake, List.of(log, med)).contains("ditahan logistik"));

        CrisisPresenter.UnitSummary unitSummary = presenter.summarizeUnits(List.of(med, sar, log));
        assertEquals(3L, unitSummary.totalUnits());
        assertEquals(1L, unitSummary.standbyUnits());
        assertEquals(1L, unitSummary.deployedUnits());
        assertEquals(1L, unitSummary.maintenanceUnits());
        assertEquals(15L, unitSummary.totalCapacity());

        assertEquals("badge error", presenter.severityBadgeTheme(8.0));
        assertEquals("badge contrast", presenter.severityBadgeTheme(5.0));
        assertEquals("badge success", presenter.severityBadgeTheme(2.0));
        assertTrue(presenter.severityLabel(8.0).contains("KRITIS"));
        assertTrue(presenter.severityLabel(5.0).contains("SEDANG"));
        assertTrue(presenter.severityLabel(2.0).contains("RENDAH"));

        assertEquals("badge", presenter.incidentStatusBadgeTheme(IncidentStatus.REPORTED));
        assertEquals("badge error", presenter.incidentStatusBadgeTheme(IncidentStatus.ACTIVE));
        assertEquals("badge contrast", presenter.incidentStatusBadgeTheme(IncidentStatus.CONTAINED));
        assertEquals("badge success", presenter.incidentStatusBadgeTheme(IncidentStatus.RESOLVED));

        assertEquals("badge success", presenter.unitStatusBadgeTheme(UnitStatus.STANDBY));
        assertEquals("badge primary", presenter.unitStatusBadgeTheme(UnitStatus.DEPLOYED));
        assertEquals("badge contrast", presenter.unitStatusBadgeTheme(UnitStatus.MAINTENANCE));

        assertTrue(presenter.incidentParametersSummary(flood).contains("cm"));
        assertTrue(presenter.incidentParametersSummary(quake).contains("SR"));
        assertTrue(presenter.incidentParametersSummary(fire).contains("Titik Api"));
    }

    @Test
    void inMemoryCrisisAiServiceGeneratesAndRecommendsDeterministically() {
        InMemoryCrisisAiService ai = new InMemoryCrisisAiService();

        assertEquals(3, ai.generateIncidents(null).size());
        assertEquals(3, ai.generateIncidents("   ").size());
        assertEquals(3, ai.generateIncidents("skenario lengkap seluruh wilayah ".repeat(4)).size());
        assertEquals(1, ai.generateIncidents("flood only").size());
        assertEquals(1, ai.generateIncidents("earthquake only").size());
        assertEquals(1, ai.generateIncidents("wildfire only").size());
        assertEquals(1, ai.generateIncidents("kebakaran hutan").size());
        assertEquals(1, ai.generateIncidents("titik api hutan").size());
        assertEquals(IncidentType.FLOOD, ai.generateIncidents("banjir bandang").getFirst().getIncidentType());

        FloodIncident flood = new FloodIncident("u1", new IncidentDetails("Banjir", "D", "L", 10, null), 100, 10);
        EarthquakeIncident quake = new EarthquakeIncident("u1", new IncidentDetails("Gempa", "D", "L", 10, null), 6, 10);
        WildfireIncident fire = new WildfireIncident("u1", new IncidentDetails("Api", "D", "L", 10, null), 30, 5);

        SearchAndRescueUnit sar = new SearchAndRescueUnit("u1", "SAR-1", 5);
        MedicalTeam med = new MedicalTeam("u1", "Med-1", 5);
        LogisticsConvoy log = new LogisticsConvoy("u1", "Log-1", 5);

        AiTacticalPlan plan = ai.recommendDeployments(
                List.of(flood, quake, fire), List.of(sar, med, log));
        assertEquals(3, plan.getRecommendations().size());

        // Also cover generic Incident fallback branch in buildRationale via anonymous subclass
        AbstractDisasterIncident custom = new AbstractDisasterIncident(
                "u1", new IncidentDetails("Custom", "D", "L", 1, null)) {
            @Override
            public IncidentType getIncidentType() {
                return IncidentType.FLOOD;
            }

            @Override
            public double calculateSeverityIndex() {
                return 1.0;
            }

            @Override
            public void simulateHourlyProgression() {
                // No-op: test stub only exercises fallback branch.
            }
        };
        AiTacticalPlan customPlan = ai.recommendDeployments(List.of(custom), List.of(med));
        assertFalse(customPlan.getRecommendations().isEmpty());
        List<AiGeneratedIncident> all = ai.generateIncidents("generic");
        assertEquals(3, all.size());

        assertEquals(3, ai.generateUnits(null).size());
        assertEquals(3, ai.generateUnits("armada umum").size());
        assertEquals(1, ai.generateUnits("medis").size());
        assertEquals(1, ai.generateUnits("medical").size());
        assertEquals(1, ai.generateUnits("sar").size());
        assertEquals(1, ai.generateUnits("evakuasi").size());
        assertEquals(1, ai.generateUnits("logistik").size());
        assertEquals(1, ai.generateUnits("logistics").size());

        assertEquals(3, ai.generateFullScenario("skenario lengkap").getUnits().size());

        assertEquals(4, ai.generateActionChecklist(flood).size());
        assertEquals(4, ai.generateActionChecklist(quake).size());
        assertEquals(4, ai.generateActionChecklist(fire).size());
    }

    @Test
    void crisisReportExporterFormatsCsvAndSitRepMarkdown() {
        CrisisPresenter presenter = new CrisisPresenter();
        CrisisReportExporter exporter = new CrisisReportExporter(presenter);

        String emptyCsv = exporter.toCsv(List.of(), List.of());
        assertTrue(emptyCsv.startsWith("id,judul,"));
        String emptyMd = exporter.toSituationReportMarkdown(null, List.of(), List.of());
        assertTrue(emptyMd.contains("Operator: -"));
        assertTrue(emptyMd.contains("Belum ada insiden tercatat."));
        assertTrue(emptyMd.contains("Belum ada unit respon terdaftar."));

        String blankOpMd = exporter.toSituationReportMarkdown("  ", List.of(), List.of());
        assertTrue(blankOpMd.contains("Operator: -"));

        FloodIncident f1 = new FloodIncident("u1", new IncidentDetails("Banjir, Besar", "D", "Medan", 120, null), 180, 15);
        EarthquakeIncident q1 = new EarthquakeIncident("u1", new IncidentDetails("Gempa\rToba", "D", "Toba", 50, null), 6.1, 12);
        WildfireIncident w1 = new WildfireIncident("u1", new IncidentDetails("Api \"Hutan\"", "D", "Riau", 30, null), 20, 4);
        WildfireIncident w2 = new WildfireIncident("u1", new IncidentDetails("Api\nBaris", "D", "Jambi", 20, null), 15, 2);
        MedicalTeam med = new MedicalTeam("u1", "Med-1", 8);
        med.deployTo(f1.getId());
        SearchAndRescueUnit sar = new SearchAndRescueUnit("u1", "SAR-1", 5);

        String csv = exporter.toCsv(List.of(f1, q1, w1, w2), List.of(med, sar));
        assertTrue(csv.contains("\"Banjir, Besar\""));
        assertTrue(csv.contains("\"Gempa\rToba\""));
        assertTrue(csv.contains("\"Api \"\"Hutan\"\"\""));
        assertTrue(csv.contains("\"Api\nBaris\""));
        assertTrue(csv.contains("Med-1"));

        String md = exporter.toSituationReportMarkdown("Komandan Budi", List.of(f1, q1), List.of(med, sar));
        assertTrue(md.contains("Operator: Komandan Budi"));
        assertTrue(md.contains("Banjir, Besar"));
        assertTrue(md.contains("-> Insiden " + f1.getId()));
        assertTrue(md.contains("SAR-1"));
    }
}
