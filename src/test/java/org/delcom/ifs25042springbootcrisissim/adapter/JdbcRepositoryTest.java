package org.delcom.ifs25042springbootcrisissim.adapter;

import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcHelper;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcIncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.SchemaInitializer;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentDetails;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentSnapshot;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JdbcRepositoryTest {

    private JdbcHelper jdbcHelper;
    private JdbcUserRepository userRepo;
    private JdbcIncidentRepository incidentRepo;
    private JdbcIncidentEventRepository incidentEventRepo;
    private JdbcResponseUnitRepository unitRepo;

    @BeforeEach
    void setupH2() {
        jdbcHelper = new JdbcHelper("jdbc:h2:mem:crisissim_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        new SchemaInitializer(jdbcHelper).initialize();
        jdbcHelper.executeUpdate("DELETE FROM response_units");
        jdbcHelper.executeUpdate("DELETE FROM incidents");
        jdbcHelper.executeUpdate("DELETE FROM users");
        userRepo = new JdbcUserRepository(jdbcHelper);
        incidentRepo = new JdbcIncidentRepository(jdbcHelper);
        incidentEventRepo = new JdbcIncidentEventRepository(jdbcHelper);
        unitRepo = new JdbcResponseUnitRepository(jdbcHelper);
    }

    @Test
    void jdbcUserRepositoryCrudAndLookup() {
        User user = new User("Operator", "Operator Satu", "hash1", Role.USER);
        userRepo.save(user);

        assertTrue(userRepo.findById(user.getId()).isPresent());
        assertTrue(userRepo.findByUsername("OPERATOR").isPresent());
        assertTrue(userRepo.findByUsername(null).isEmpty());
        assertTrue(userRepo.findByUsername(" ").isEmpty());
        assertTrue(userRepo.findByUsername("missing").isEmpty());
        assertEquals(1, userRepo.findAll().size());

        user.updateProfile("Operator Dua", "/uploads/avatars/a.png");
        userRepo.save(user);
        assertEquals("Operator Dua", userRepo.findById(user.getId()).orElseThrow().getFullName());

        userRepo.deleteById(user.getId());
        assertTrue(userRepo.findById(user.getId()).isEmpty());
    }

        @Test
        void schemaInitializerWidensExistingPasswordHashColumnWithoutLosingUsers() {
        JdbcHelper legacyHelper = new JdbcHelper(
            "jdbc:h2:mem:legacy_schema;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        legacyHelper.executeUpdate("""
            CREATE TABLE users (
                id VARCHAR(36) PRIMARY KEY,
                username VARCHAR(64) NOT NULL UNIQUE,
                full_name VARCHAR(120) NOT NULL,
                password_hash VARCHAR(64) NOT NULL,
                role VARCHAR(16) NOT NULL,
                avatar_path VARCHAR(255),
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """);
        legacyHelper.executeUpdate(
            "INSERT INTO users (id, username, full_name, password_hash, role) VALUES (?, ?, ?, ?, ?)",
            "legacy-id", "legacy-user", "Legacy User", "a".repeat(64), "USER");

        new SchemaInitializer(legacyHelper).initialize();
        JdbcUserRepository legacyRepo = new JdbcUserRepository(legacyHelper);
        assertTrue(legacyRepo.findById("legacy-id").isPresent());
        legacyRepo.save(new User("legacy-id", "legacy-user", "Legacy User", "b".repeat(100),
            Role.USER, null, Instant.parse("2026-01-01T00:00:00Z")));

        assertEquals(100, legacyRepo.findById("legacy-id").orElseThrow().getPasswordHash().length());
        }

    @Test
    void jdbcIncidentRepositoryJoinFilterSortUpdateAndDelete() {
        User user = userRepo.save(new User("user1", "User 1", "h", Role.USER));

        FloodIncident flood = new FloodIncident(
                new IncidentSnapshot("inc-1", user.getId(), new IncidentDetails("Banjir", "D", "Medan", 300, "/c1.png"),
                        IncidentStatus.ACTIVE, 8.5, Instant.parse("2026-01-01T10:00:00Z")),
                250.0, 20.0);
        EarthquakeIncident quake = new EarthquakeIncident(
                new IncidentSnapshot("inc-2", user.getId(), new IncidentDetails("Gempa", "D", "Toba", 150, null),
                        IncidentStatus.CONTAINED, 6.2, Instant.parse("2026-01-02T10:00:00Z")),
                6.0, 20.0);
        WildfireIncident fire = new WildfireIncident(
                new IncidentSnapshot("inc-3", user.getId(), new IncidentDetails("Api", "D", "Riau", 50, null),
                        IncidentStatus.RESOLVED, 0.0, Instant.parse("2026-01-03T10:00:00Z")),
                40.0, 10);

        incidentRepo.saveAll(List.of(flood, quake, fire));
        assertEquals(3, incidentRepo.findAll().size());
        assertTrue(incidentRepo.findById(flood.getId()).isPresent());

        // Update existing polymorphic rows
        flood.updateFloodParameters(280.0, 25.0);
        quake.updateEarthquakeParameters(6.5, 15.0);
        fire.updateWildfireParameters(50.0, 12);
        incidentRepo.save(flood);
        incidentRepo.save(quake);
        incidentRepo.save(fire);
        assertEquals(280.0, ((FloodIncident) incidentRepo.findById("inc-1").orElseThrow()).getWaterLevelCm());
        assertEquals(6.5, ((EarthquakeIncident) incidentRepo.findById("inc-2").orElseThrow()).getMagnitude());
        assertEquals(12, ((WildfireIncident) incidentRepo.findById("inc-3").orElseThrow()).getHotspotCount());

        // Verify anonymous/non-standard AbstractDisasterIncident branch in upsertIncident
        AbstractDisasterIncident custom = new AbstractDisasterIncident(
                user.getId(), new IncidentDetails("Other", "D", "L", 1, null)) {
            @Override
            public org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType getIncidentType() {
                return org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType.FLOOD;
            }

            @Override
            public double calculateSeverityIndex() {
                return 1.0;
            }

            @Override
            public void simulateHourlyProgression() {
                // No-op: test stub only exercises upsertIncident branch.
            }
        };
        incidentRepo.save(custom);
        incidentRepo.deleteById(custom.getId());

        // Filter & Sort combinations
        assertEquals(3, incidentRepo.findByUserId(
                user.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST).size());
        assertEquals(1, incidentRepo.findByUserId(
                user.getId(), IncidentStatusFilter.ACTIVE, IncidentTypeFilter.FLOOD, SortOption.OLDEST_FIRST).size());
        assertEquals(1, incidentRepo.findByUserId(
                user.getId(), IncidentStatusFilter.CONTAINED, IncidentTypeFilter.EARTHQUAKE, SortOption.SEVERITY_DESC).size());
        assertEquals(1, incidentRepo.findByUserId(
                user.getId(), IncidentStatusFilter.RESOLVED, IncidentTypeFilter.WILDFIRE, SortOption.AFFECTED_DESC).size());

        List<AbstractDisasterIncident> newest = incidentRepo.findByUserId(
                user.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST);
        assertEquals("inc-3", newest.getFirst().getId());

        incidentRepo.deleteById(fire.getId());
        assertTrue(incidentRepo.findById(fire.getId()).isEmpty());
    }

        @Test
        void jdbcIncidentEventRepositoryPersistsOrdersUpdatesAndCascades() {
        User user = userRepo.save(new User("history-user", "History User", "hash", Role.USER));
        FloodIncident incident = (FloodIncident) incidentRepo.save(
            new FloodIncident(user.getId(), new IncidentDetails("Banjir", "D", "L", 20, null), 100, 4));
        Instant older = Instant.parse("2026-12-08T10:00:00Z");
        Instant newer = Instant.parse("2026-12-08T11:00:00Z");
        IncidentEvent first = incidentEventRepo.save(new IncidentEvent(
            "event-created", incident.getId(), user.getId(), IncidentEventType.INCIDENT_CREATED,
            "Insiden dicatat", older));
        incidentEventRepo.save(new IncidentEvent(
            "event-status", incident.getId(), user.getId(), IncidentEventType.STATUS_CHANGED,
            "Status diperbarui", newer));

        assertTrue(incidentEventRepo.findById(first.getId()).isPresent());
        assertEquals(2, incidentEventRepo.findAll().size());
        assertEquals("Status diperbarui", incidentEventRepo.findByIncidentId(incident.getId()).getFirst().getSummary());

        incidentEventRepo.save(new IncidentEvent(
                first.getId(), incident.getId(), user.getId(), IncidentEventType.INCIDENT_CREATED,
                "Insiden dicatat (revisi)", older));
        assertEquals("Insiden dicatat (revisi)",
                incidentEventRepo.findById(first.getId()).orElseThrow().getSummary());

        incidentEventRepo.deleteById(first.getId());
        assertTrue(incidentEventRepo.findById(first.getId()).isEmpty());

        FloodIncident secondIncident = (FloodIncident) incidentRepo.save(
                new FloodIncident(user.getId(), new IncidentDetails("Banjir Dua", "D", "L", 10, null), 90, 2));
        incidentEventRepo.save(new IncidentEvent(
                "event-second", secondIncident.getId(), user.getId(), IncidentEventType.INCIDENT_CREATED,
                "Insiden kedua", newer));
        incidentEventRepo.deleteByIncidentId(secondIncident.getId());
        assertTrue(incidentEventRepo.findByIncidentId(secondIncident.getId()).isEmpty());

        incidentRepo.deleteById(incident.getId());
        assertTrue(incidentEventRepo.findByIncidentId(incident.getId()).isEmpty());
        }

    @Test
    void jdbcResponseUnitRepositoryCrudAndHelperErrorBranches() {
        User user = userRepo.save(new User("user2", "User 2", "h", Role.USER));
        FloodIncident flood = (FloodIncident) incidentRepo.save(
                new FloodIncident(user.getId(), new IncidentDetails("Banjir", "D", "L", 10, null), 100, 10));

        MedicalTeam med = new MedicalTeam(user.getId(), "Med-1", 5);
        SearchAndRescueUnit sar = new SearchAndRescueUnit(user.getId(), "SAR-1", 6);
        LogisticsConvoy log = new LogisticsConvoy(user.getId(), "Log-1", 7);
        sar.deployTo(flood.getId());

        unitRepo.saveAll(List.of(med, sar, log));
        assertEquals(3, unitRepo.findAll().size());
        assertEquals(3, unitRepo.findByUserId(user.getId()).size());
        assertEquals(1, unitRepo.findByAssignedIncidentId(flood.getId()).size());
        assertTrue(unitRepo.findById(sar.getId()).isPresent());

        med.updateDetails("Med-Updated", 12);
        unitRepo.save(med);
        assertEquals("Med-Updated", unitRepo.findById(med.getId()).orElseThrow().getUnitName());
        assertEquals(UnitStatus.DEPLOYED, unitRepo.findById(sar.getId()).orElseThrow().getStatus());

        unitRepo.deleteById(log.getId());
        assertTrue(unitRepo.findById(log.getId()).isEmpty());

        // Test JdbcHelper rollback and connection failure branches
        assertThrows(DomainException.class, () -> jdbcHelper.inTransaction(conn -> {
            jdbcHelper.executeUpdate(conn, "INVALID SQL SYNTAX");
            return null;
        }));
        assertThrows(RuntimeException.class, () -> jdbcHelper.inTransaction(conn -> {
            throw new IllegalStateException("boom");
        }));

        JdbcHelper badHelper = new JdbcHelper("jdbc:invalid:url", "sa", "");
        assertThrows(DomainException.class, () -> badHelper.executeUpdate("SELECT 1"));
        assertThrows(DomainException.class, () -> badHelper.inTransaction(conn -> null));
    }
}
