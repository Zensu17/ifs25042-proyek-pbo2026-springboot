package org.delcom.ifs25042springbootcrisissim.domain;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentDetails;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentHazardMetrics;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentSnapshot;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.LogisticsConvoy;
import org.delcom.ifs25042springbootcrisissim.domain.entity.MedicalTeam;
import org.delcom.ifs25042springbootcrisissim.domain.entity.Role;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SearchAndRescueUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SimulationTickReport;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.EntityNotFoundException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.Security;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainTest {

    private static String legacySha256Hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new AssertionError(ex);
        }
    }

    @Test
    void passwordHasherHashesVerifiesAndRejectsInvalidInputs() {
        String hash = PasswordHasher.hash("secret123");
        String secondHash = PasswordHasher.hash("secret123");
        assertTrue(hash.startsWith("pbkdf2$"));
        assertNotEquals(hash, secondHash);
        assertFalse(PasswordHasher.needsUpgrade(hash));
        assertTrue(PasswordHasher.verify("secret123", hash));
        assertFalse(PasswordHasher.verify("wrong", hash));
        String legacyHash = legacySha256Hash("legacy1234");
        assertTrue(PasswordHasher.needsUpgrade(legacyHash));
        assertTrue(PasswordHasher.needsUpgrade(null));
        assertTrue(PasswordHasher.verify("legacy1234", legacyHash));
        assertFalse(PasswordHasher.verify(null, hash));
        assertFalse(PasswordHasher.verify(" ", hash));
        assertFalse(PasswordHasher.verify("secret123", null));
        assertFalse(PasswordHasher.verify("secret123", " "));
        assertFalse(PasswordHasher.verify("secret123", "malformed"));

        assertThrows(ValidationException.class, () -> PasswordHasher.hash(null));
        assertThrows(ValidationException.class, () -> PasswordHasher.hash("  "));
    }

        @Test
        void rejectsMalformedPbkdf2Hashes() {
                String hash = PasswordHasher.hash("secret123");
                String[] parts = hash.split("\\$");
                String validSalt = parts[2];
                String validKey = parts[3];
                String shortBytes = Base64.getEncoder().encodeToString(new byte[1]);

                assertFalse(PasswordHasher.verify("secret123", "pbkdf2$bad"));
                assertFalse(PasswordHasher.verify("secret123", "pbkdf2$not-a-number$" + validSalt + "$" + validKey));
                assertFalse(PasswordHasher.verify("secret123", "pbkdf2$1$" + validSalt + "$" + validKey));
                assertFalse(PasswordHasher.verify("secret123", "pbkdf2$210000$%%%$" + validKey));
                assertFalse(PasswordHasher.verify("secret123", "pbkdf2$210000$" + shortBytes + "$" + validKey));
                assertFalse(PasswordHasher.verify("secret123", "pbkdf2$210000$" + validSalt + "$" + shortBytes));
        }

        @Test
        void failsClosedWhenRequiredCryptoAlgorithmsAreUnavailable() {
                PasswordHasher.hash("warmup123");
                String legacyHash = legacySha256Hash("legacy1234");
                Provider[] providers = Security.getProviders();
                try {
                        for (Provider provider : providers) {
                                Security.removeProvider(provider.getName());
                        }
                        assertThrows(DomainException.class, () -> PasswordHasher.hash("secret123"));
                        assertFalse(PasswordHasher.verify("legacy1234", legacyHash));
                } finally {
                        for (int index = 0; index < providers.length; index++) {
                                Security.insertProviderAt(providers[index], index + 1);
                        }
                }
        }

    @Test
    void exceptionsPreserveMessageAndCause() {
        RuntimeException cause = new RuntimeException("root");
        DomainException domainEx = new DomainException("msg", cause);
        assertEquals("msg", domainEx.getMessage());
        assertEquals(cause, domainEx.getCause());
        assertEquals("not found", new EntityNotFoundException("not found").getMessage());
    }

    @Test
    void incidentEventValidatesAndExposesChronologyFields() {
        Instant occurredAt = Instant.parse("2026-12-08T10:00:00Z");
        IncidentEvent event = new IncidentEvent(
                "event-1", "incident-1", "user-1", IncidentEventType.STATUS_CHANGED,
                "Status diubah menjadi Aktif", occurredAt);

        assertEquals("event-1", event.getId());
        assertEquals("incident-1", event.getIncidentId());
        assertEquals("user-1", event.getActorUserId());
        assertEquals(IncidentEventType.STATUS_CHANGED, event.getType());
        assertEquals("Status insiden diperbarui", IncidentEventType.STATUS_CHANGED.getLabel());
        assertEquals("Status diubah menjadi Aktif", event.getSummary());
        assertEquals(occurredAt, event.getOccurredAt());
        assertNotNull(new IncidentEvent("incident-1", "user-1", IncidentEventType.OPERATOR_NOTE, "Catatan"));

        assertThrows(ValidationException.class, () -> new IncidentEvent(null, "i", "u",
                IncidentEventType.OPERATOR_NOTE, "Catatan", occurredAt));
        assertThrows(ValidationException.class, () -> new IncidentEvent("e", " ", "u",
                IncidentEventType.OPERATOR_NOTE, "Catatan", occurredAt));
        assertThrows(ValidationException.class, () -> new IncidentEvent("e", "i", null,
                IncidentEventType.OPERATOR_NOTE, "Catatan", occurredAt));
        assertThrows(ValidationException.class, () -> new IncidentEvent("e", "i", "u",
                null, "Catatan", occurredAt));
        assertThrows(ValidationException.class, () -> new IncidentEvent("e", "i", "u",
                IncidentEventType.OPERATOR_NOTE, " ", occurredAt));
        assertThrows(ValidationException.class, () -> new IncidentEvent("e", "i", "u",
                IncidentEventType.OPERATOR_NOTE, "Catatan", null));
    }

    @Test
    void userValidatesInvariantsAndMutatesProfileAndPassword() {
        User admin = new User("Admin01", "Admin Utama", "hash1", Role.ADMIN);
        assertTrue(admin.isAdmin());
        assertEquals("admin01", admin.getUsername());
        assertNotNull(admin.getCreatedAt());

        admin.updateProfile("Admin Baru", "/uploads/avatars/a.png");
        assertEquals("Admin Baru", admin.getFullName());
        assertEquals("/uploads/avatars/a.png", admin.getAvatarPath());
        admin.changePasswordHash("hash2");
        assertEquals("hash2", admin.getPasswordHash());

        User regular = new User("id-1", "user01", "User Satu", "h", Role.USER, null, null);
        assertFalse(regular.isAdmin());
        assertNotNull(regular.getCreatedAt());

        assertThrows(ValidationException.class, () -> new User(null, "u1", "n", "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User(" ", "u1", "n", "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", " ", "n", "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", "ab", "n", "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", null, "n", "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", "abc", " ", "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", "abc", null, "h", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", "abc", "Nama", " ", Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", "abc", "Nama", null, Role.USER, null, null));
        assertThrows(ValidationException.class, () -> new User("id", "abc", "Nama", "h", null, null, null));

        assertThrows(ValidationException.class, () -> admin.updateProfile(" ", null));
        assertThrows(ValidationException.class, () -> admin.updateProfile(null, null));
        assertThrows(ValidationException.class, () -> admin.changePasswordHash(" "));
        assertThrows(ValidationException.class, () -> admin.changePasswordHash(null));
    }

    @Test
    void floodEarthquakeAndWildfireCalculatePolymorphicSeverityAndProgress() {
        FloodIncident flood = new FloodIncident("u1", new IncidentDetails("Banjir", "Desc", "Medan", 100, "/img.png"), 150.0, 25.0);
        assertEquals(IncidentType.FLOOD, flood.getIncidentType());
        assertEquals(5.0, flood.getSeverityScore());
        assertTrue(flood.isOpen());
        flood.simulateHourlyProgression();
        assertEquals(165.0, flood.getWaterLevelCm());
        assertEquals(26.5, flood.getFloodedAreaSqKm());
        flood.updateFloodParameters(300.0, 50.0);
        assertEquals(10.0, flood.getSeverityScore());
        assertThrows(ValidationException.class, () -> flood.updateFloodParameters(-1, 10));
        assertThrows(ValidationException.class, () -> flood.updateFloodParameters(10, -1));

        EarthquakeIncident quake = new EarthquakeIncident("u1", new IncidentDetails("Gempa", "Desc", "Toba", 100, null), 6.0, 50.0);
        assertEquals(IncidentType.EARTHQUAKE, quake.getIncidentType());
        assertEquals(6.4, quake.getSeverityScore());
        quake.simulateHourlyProgression();
        assertEquals(110, quake.getAffectedPeople());
        quake.updateEarthquakeParameters(0.0, 100.0);
        assertEquals(0.0, quake.getSeverityScore());
        assertThrows(ValidationException.class, () -> quake.updateEarthquakeParameters(-0.1, 10));
        assertThrows(ValidationException.class, () -> quake.updateEarthquakeParameters(10.1, 10));
        assertThrows(ValidationException.class, () -> quake.updateEarthquakeParameters(5.0, 0));

        WildfireIncident fire = new WildfireIncident("u1", new IncidentDetails("Api", "Desc", "Riau", 50, null), 40.0, 10);
        assertEquals(IncidentType.WILDFIRE, fire.getIncidentType());
        assertEquals(5.0, fire.getSeverityScore());
        fire.simulateHourlyProgression();
        assertEquals(12, fire.getHotspotCount());
        fire.updateWildfireParameters(80.0, 20);
        assertEquals(10.0, fire.getSeverityScore());
        assertThrows(ValidationException.class, () -> fire.updateWildfireParameters(-1, 5));
        assertThrows(ValidationException.class, () -> fire.updateWildfireParameters(10, -1));
    }

    @Test
    void incidentLifecycleValidationAndCommonMutations() {
        FloodIncident incident = new FloodIncident("u1", new IncidentDetails("Banjir", "Desc", "Lokasi", 50, null), 90.0, 10.0);
        incident.updateCommonFields("Banjir Update", "Desc Baru", "Lokasi Baru", 80, "/cover.png");
        assertEquals("Banjir Update", incident.getTitle());
        assertEquals("Desc Baru", incident.getDescription());
        assertEquals("Lokasi Baru", incident.getLocation());
        assertEquals(80, incident.getAffectedPeople());
        assertEquals("/cover.png", incident.getCoverImagePath());

        incident.reduceSeverity(1.0);
        incident.reduceSeverity(0.0);
        incident.adjustSeverityTo(-5.0);
        assertEquals(0.0, incident.getSeverityScore());
        incident.adjustSeverityTo(15.0);
        assertEquals(10.0, incident.getSeverityScore());
        incident.reduceAffectedPeople(10);
        incident.reduceAffectedPeople(0);
        incident.increaseAffectedPeople(0);
        assertEquals(70, incident.getAffectedPeople());

        incident.activate();
        assertEquals(IncidentStatus.ACTIVE, incident.getStatus());
        assertTrue(incident.isOpen());

        incident.contain();
        assertEquals(IncidentStatus.CONTAINED, incident.getStatus());
        assertFalse(incident.isOpen());

        incident.resolve();
        assertEquals(IncidentStatus.RESOLVED, incident.getStatus());
        assertEquals(0.0, incident.getSeverityScore());
        assertThrows(ValidationException.class, incident::activate);
        assertThrows(ValidationException.class, incident::contain);

        assertThrows(ValidationException.class, () -> incident.updateCommonFields(" ", "d", "l", 1, null));
        assertThrows(ValidationException.class, () -> incident.updateCommonFields("t", " ", "l", 1, null));
        assertThrows(ValidationException.class, () -> incident.updateCommonFields("t", "d", " ", 1, null));
        assertThrows(ValidationException.class, () -> incident.updateCommonFields("t", "d", "l", -1, null));

        assertThrows(ValidationException.class, () -> new FloodIncident(
                new IncidentSnapshot(null, "u1", new IncidentDetails("t", "d", "l", 0, null), IncidentStatus.REPORTED, 1.0, null),
                1.0, 1.0));
        assertThrows(ValidationException.class, () -> new FloodIncident(
                new IncidentSnapshot(" ", "u1", new IncidentDetails("t", "d", "l", 0, null), IncidentStatus.REPORTED, 1.0, null),
                1.0, 1.0));
        assertThrows(ValidationException.class, () -> new FloodIncident(
                new IncidentSnapshot("id", "u1", new IncidentDetails("t", "d", "l", 0, null), null, 1.0, null),
                1.0, 1.0));
        assertThrows(ValidationException.class, () -> new FloodIncident(
                new IncidentSnapshot("id", "u1", new IncidentDetails("t", "d", "l", -5, null), IncidentStatus.REPORTED, 1.0, null),
                1.0, 1.0));
    }

    @Test
    void responseUnitsApplyPolymorphicReliefAndEnforceLifecycle() {
        MedicalTeam med = new MedicalTeam("u1", "Med-1", 4);
        SearchAndRescueUnit sar = new SearchAndRescueUnit("u1", "SAR-1", 5);
        LogisticsConvoy log = new LogisticsConvoy("u1", "Log-1", 6);

        assertEquals(UnitType.MEDICAL, med.getUnitType());
        assertEquals(UnitType.SAR, sar.getUnitType());
        assertEquals(UnitType.LOGISTICS, log.getUnitType());
        assertEquals(UnitStatus.STANDBY, med.getStatus());

        FloodIncident flood = new FloodIncident("u1", new IncidentDetails("Banjir", "D", "L", 100, null), 200.0, 20.0);
        WildfireIncident fire = new WildfireIncident("u1", new IncidentDetails("Api", "D", "L", 50, null), 40.0, 10);

        double floodBefore = flood.getSeverityScore();
        med.applyReliefEffect(flood);
        assertEquals(80, flood.getAffectedPeople());
        assertTrue(flood.getSeverityScore() < floodBefore);

        double beforeSarFlood = flood.getSeverityScore();
        sar.applyReliefEffect(flood);
        assertEquals(Math.round((beforeSarFlood - 1.3) * 100.0) / 100.0, flood.getSeverityScore());

        EarthquakeIncident quake = new EarthquakeIncident("u1", new IncidentDetails("Gempa", "D", "L", 40, null), 6.0, 10.0);
        double beforeSarQuake = quake.getSeverityScore();
        sar.applyReliefEffect(quake);
        assertEquals(Math.round((beforeSarQuake - 1.3) * 100.0) / 100.0, quake.getSeverityScore());

        double beforeSarFire = fire.getSeverityScore();
        sar.applyReliefEffect(fire);
        assertEquals(Math.round((beforeSarFire - 0.5) * 100.0) / 100.0, fire.getSeverityScore());

        double beforeLogFire = fire.getSeverityScore();
        log.applyReliefEffect(fire);
        assertEquals(Math.round((beforeLogFire - 0.7) * 100.0) / 100.0, fire.getSeverityScore());

        med.deployTo(flood.getId());
        assertEquals(UnitStatus.DEPLOYED, med.getStatus());
        assertEquals(flood.getId(), med.getAssignedIncidentId());
        assertThrows(ValidationException.class, () -> med.deployTo(flood.getId()));
        assertThrows(ValidationException.class, med::setMaintenance);

        med.recall();
        assertEquals(UnitStatus.STANDBY, med.getStatus());
        assertNull(med.getAssignedIncidentId());
        med.setMaintenance();
        assertEquals(UnitStatus.MAINTENANCE, med.getStatus());
        med.markStandby();
        assertEquals(UnitStatus.STANDBY, med.getStatus());
        med.updateDetails("Med-Alpha", 8);
        assertEquals("Med-Alpha", med.getUnitName());
        assertEquals(8, med.getCapacity());

        assertThrows(ValidationException.class, () -> med.deployTo(null));
        assertThrows(ValidationException.class, () -> med.deployTo(" "));
        assertThrows(ValidationException.class, () -> med.updateDetails(null, 5));
        assertThrows(ValidationException.class, () -> med.updateDetails(" ", 5));
        assertThrows(ValidationException.class, () -> med.updateDetails("Valid", 0));

        assertThrows(ValidationException.class, () -> new MedicalTeam(null, "u1", "N", UnitStatus.STANDBY, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam(" ", "u1", "N", UnitStatus.STANDBY, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam("id", null, "N", UnitStatus.STANDBY, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam("id", " ", "N", UnitStatus.STANDBY, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam("id", "u1", null, UnitStatus.STANDBY, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam("id", "u1", " ", UnitStatus.STANDBY, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam("id", "u1", "N", null, null, 1, null));
        assertThrows(ValidationException.class, () -> new MedicalTeam("id", "u1", "N", UnitStatus.STANDBY, null, 0, null));
    }

    @Test
    void filtersSortEnumsAndAiDraftDtosWorkCorrectly() {
        assertEquals("Banjir", IncidentType.FLOOD.getLabel());
        assertEquals("Dilaporkan", IncidentStatus.REPORTED.getLabel());
        assertEquals("Semua", IncidentStatusFilter.ALL.getLabel());
        assertEquals("Semua", IncidentTypeFilter.ALL.getLabel());
        assertEquals("Terbaru di atas", SortOption.NEWEST_FIRST.getLabel());
        assertEquals("Tim Medis", UnitType.MEDICAL.getLabel());
        assertEquals("Siaga", UnitStatus.STANDBY.getLabel());

        assertTrue(IncidentStatusFilter.ALL.matches(IncidentStatus.RESOLVED));
        assertTrue(IncidentStatusFilter.ACTIVE.matches(IncidentStatus.REPORTED));
        assertTrue(IncidentStatusFilter.ACTIVE.matches(IncidentStatus.ACTIVE));
        assertFalse(IncidentStatusFilter.ACTIVE.matches(IncidentStatus.CONTAINED));
        assertTrue(IncidentStatusFilter.CONTAINED.matches(IncidentStatus.CONTAINED));
        assertFalse(IncidentStatusFilter.CONTAINED.matches(IncidentStatus.ACTIVE));
        assertTrue(IncidentStatusFilter.RESOLVED.matches(IncidentStatus.RESOLVED));
        assertFalse(IncidentStatusFilter.RESOLVED.matches(IncidentStatus.ACTIVE));

        assertTrue(IncidentTypeFilter.ALL.matches(IncidentType.WILDFIRE));
        assertTrue(IncidentTypeFilter.FLOOD.matches(IncidentType.FLOOD));
        assertFalse(IncidentTypeFilter.FLOOD.matches(IncidentType.EARTHQUAKE));
        assertTrue(IncidentTypeFilter.EARTHQUAKE.matches(IncidentType.EARTHQUAKE));
        assertFalse(IncidentTypeFilter.EARTHQUAKE.matches(IncidentType.FLOOD));
        assertTrue(IncidentTypeFilter.WILDFIRE.matches(IncidentType.WILDFIRE));
        assertFalse(IncidentTypeFilter.WILDFIRE.matches(IncidentType.FLOOD));

        Instant t1 = Instant.parse("2026-01-01T00:00:00Z");
        Instant t2 = Instant.parse("2026-01-02T00:00:00Z");
        FloodIncident olderHighSev = new FloodIncident(
                new IncidentSnapshot("1", "u1", new IncidentDetails("A", "D", "L", 10, null), IncidentStatus.ACTIVE, 9.0, t1),
                250, 40);
        FloodIncident newerLowSev = new FloodIncident(
                new IncidentSnapshot("2", "u1", new IncidentDetails("B", "D", "L", 500, null), IncidentStatus.ACTIVE, 3.0, t2),
                50, 5);
        List<AbstractDisasterIncident> items = List.of(olderHighSev, newerLowSev);

        assertEquals("2", items.stream().sorted(SortOption.NEWEST_FIRST.comparator()).findFirst().orElseThrow().getId());
        assertEquals("1", items.stream().sorted(SortOption.OLDEST_FIRST.comparator()).findFirst().orElseThrow().getId());
        assertEquals("1", items.stream().sorted(SortOption.SEVERITY_DESC.comparator()).findFirst().orElseThrow().getId());
        assertEquals("2", items.stream().sorted(SortOption.AFFECTED_DESC.comparator()).findFirst().orElseThrow().getId());

        AiGeneratedIncident floodDraft = new AiGeneratedIncident(
                IncidentType.FLOOD, "T", "D", "L", -5, new IncidentHazardMetrics(-1, -2, 0.0, 0.0, -3, -4));
        assertEquals("D", floodDraft.getDescription());
        assertEquals("L", floodDraft.getLocation());
        assertEquals(0, floodDraft.getAffectedPeople());
        assertEquals(0.0, floodDraft.getWaterLevelCm());
        assertEquals(0.0, floodDraft.getFloodedAreaSqKm());
        assertEquals(1.0, floodDraft.getMagnitude());
        assertEquals(1.0, floodDraft.getDepthKm());
        assertEquals(0.0, floodDraft.getWindSpeedKmh());
        assertEquals(0, floodDraft.getHotspotCount());
        assertEquals(0.0, floodDraft.previewSeverityScore());
        assertTrue(floodDraft.toDomainIncident("u1") instanceof FloodIncident);

        AiGeneratedIncident quakeDraft = new AiGeneratedIncident(
                IncidentType.EARTHQUAKE, "T", "D", "L", 10, new IncidentHazardMetrics(0, 0, 12.0, 5.0, 0, 0));
        assertEquals(10.0, quakeDraft.getMagnitude());
        assertTrue(quakeDraft.toDomainIncident("u1") instanceof EarthquakeIncident);

        AiGeneratedIncident fireDraft = new AiGeneratedIncident(
                IncidentType.WILDFIRE, "T", "D", "L", 10, new IncidentHazardMetrics(0, 0, 5.0, 5.0, 20.0, 4));
        assertTrue(fireDraft.toDomainIncident("u1") instanceof WildfireIncident);

        IncidentHazardMetrics validMetrics = new IncidentHazardMetrics(0, 0, 5, 5, 0, 0);
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                null, "T", "D", "L", 1, validMetrics));
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                IncidentType.FLOOD, null, "D", "L", 1, validMetrics));
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                IncidentType.FLOOD, " ", "D", "L", 1, validMetrics));
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                IncidentType.FLOOD, "T", null, "L", 1, validMetrics));
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                IncidentType.FLOOD, "T", " ", "L", 1, validMetrics));
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                IncidentType.FLOOD, "T", "D", null, 1, validMetrics));
        assertThrows(ValidationException.class, () -> new AiGeneratedIncident(
                IncidentType.FLOOD, "T", "D", " ", 1, validMetrics));

        AiTacticalPlan blankPlan = new AiTacticalPlan(" ", null);
        assertEquals("Ringkasan taktis tidak tersedia.", blankPlan.getSituationSummary());
        assertTrue(blankPlan.getRecommendations().isEmpty());

        AiTacticalPlan nullSummaryPlan = new AiTacticalPlan(null, List.of());
        assertEquals("Ringkasan taktis tidak tersedia.", nullSummaryPlan.getSituationSummary());

        AiGeneratedUnit uMed = new AiGeneratedUnit(UnitType.MEDICAL, "Med AI", 0, null);
        AiGeneratedUnit uSar = new AiGeneratedUnit(UnitType.SAR, "SAR AI", 999, " ");
        AiGeneratedUnit uLog = new AiGeneratedUnit(UnitType.LOGISTICS, "Log AI", 20, "Suplai logistik");
        assertEquals(UnitType.MEDICAL, uMed.getUnitType());
        assertEquals("Med AI", uMed.getUnitName());
        assertEquals(1, uMed.getCapacity());
        assertEquals("Unit respon hasil rekomendasi AI.", uMed.getRationale());
        assertEquals(500, uSar.getCapacity());
        assertEquals("Suplai logistik", uLog.getRationale());
        assertTrue(uMed.toDomainUnit("u1") instanceof MedicalTeam);
        assertTrue(uSar.toDomainUnit("u1") instanceof SearchAndRescueUnit);
        assertTrue(uLog.toDomainUnit("u1") instanceof LogisticsConvoy);

        assertThrows(ValidationException.class, () -> new AiGeneratedUnit(null, "A", 1, "r"));
        assertThrows(ValidationException.class, () -> new AiGeneratedUnit(UnitType.SAR, null, 1, "r"));
        assertThrows(ValidationException.class, () -> new AiGeneratedUnit(UnitType.SAR, " ", 1, "r"));

        AiCrisisScenario emptyScenario = new AiCrisisScenario(null, " ", null, null);
        assertEquals("Skenario Krisis AI", emptyScenario.getScenarioTitle());
        assertEquals("Simulasi skenario darurat terpadu hasil generasi AI.", emptyScenario.getBriefing());
        assertTrue(emptyScenario.getIncidents().isEmpty());
        assertTrue(emptyScenario.getUnits().isEmpty());

        AiCrisisScenario fullScenario = new AiCrisisScenario(" ", null, List.of(floodDraft), List.of(uMed));
        assertEquals("Skenario Krisis AI", fullScenario.getScenarioTitle());
        assertEquals(1, fullScenario.getIncidents().size());
        assertEquals(1, fullScenario.getUnits().size());

        AiCrisisScenario namedScenario = new AiCrisisScenario("Operasi Toba", "Briefing singkat", List.of(), List.of());
        assertEquals("Operasi Toba", namedScenario.getScenarioTitle());
        assertEquals("Briefing singkat", namedScenario.getBriefing());

        SimulationTickReport emptyTick = new SimulationTickReport(3, 0, 0.0, 0.0, 0, 0, null);
        assertEquals(3, emptyTick.getHoursSimulated());
        assertEquals(0, emptyTick.getIncidentsProcessed());
        assertEquals(0.0, emptyTick.getAverageSeverityBefore());
        assertEquals(0.0, emptyTick.getAverageSeverityAfter());
        assertEquals(0, emptyTick.getAffectedBefore());
        assertEquals(0, emptyTick.getAffectedAfter());
        assertTrue(emptyTick.getIncidentSummaries().isEmpty());

        SimulationTickReport filledTick = new SimulationTickReport(2, 1, 5.0, 4.2, 100, 90, List.of("Ringkasan 1"));
        assertEquals(1, filledTick.getIncidentSummaries().size());
    }
}
