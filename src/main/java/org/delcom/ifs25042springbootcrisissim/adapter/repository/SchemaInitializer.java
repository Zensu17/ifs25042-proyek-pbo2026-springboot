package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import java.sql.Statement;
import java.util.List;

public class SchemaInitializer {

    private static final List<String> DDL_STATEMENTS = List.of(
            """
            CREATE TABLE IF NOT EXISTS users (
                id VARCHAR(36) PRIMARY KEY,
                username VARCHAR(64) NOT NULL UNIQUE,
                full_name VARCHAR(120) NOT NULL,
                password_hash VARCHAR(255) NOT NULL,
                role VARCHAR(16) NOT NULL CHECK (CASE WHEN role = 'ADMIN' THEN 1 WHEN role = 'USER' THEN 1 ELSE 0 END = 1),
                avatar_path VARCHAR(255),
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS incidents (
                id VARCHAR(36) PRIMARY KEY,
                user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                title VARCHAR(150) NOT NULL,
                description TEXT NOT NULL,
                location VARCHAR(150) NOT NULL,
                incident_type VARCHAR(20) NOT NULL CHECK (CASE WHEN incident_type = 'FLOOD' THEN 1 WHEN incident_type = 'EARTHQUAKE' THEN 1 WHEN incident_type = 'WILDFIRE' THEN 1 ELSE 0 END = 1),
                status VARCHAR(20) NOT NULL CHECK (CASE WHEN status = 'REPORTED' THEN 1 WHEN status = 'ACTIVE' THEN 1 WHEN status = 'CONTAINED' THEN 1 WHEN status = 'RESOLVED' THEN 1 ELSE 0 END = 1),
                affected_people INT NOT NULL CHECK (affected_people >= 0),
                severity_score DOUBLE PRECISION NOT NULL CHECK (severity_score >= 0 AND severity_score <= 10),
                cover_image_path VARCHAR(255),
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """,
            "CREATE INDEX IF NOT EXISTS idx_incidents_user_created ON incidents(user_id, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_incidents_user_status_created ON incidents(user_id, status, created_at DESC)",
            """
            CREATE TABLE IF NOT EXISTS incident_events (
                id VARCHAR(36) PRIMARY KEY,
                incident_id VARCHAR(36) NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
                actor_user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                event_type VARCHAR(40) NOT NULL,
                summary TEXT NOT NULL,
                occurred_at TIMESTAMP NOT NULL
            )
            """,
            "CREATE INDEX IF NOT EXISTS idx_incident_events_incident_time ON incident_events(incident_id, occurred_at DESC)",
            """
            CREATE TABLE IF NOT EXISTS incident_floods (
                incident_id VARCHAR(36) PRIMARY KEY REFERENCES incidents(id) ON DELETE CASCADE,
                water_level_cm DOUBLE PRECISION NOT NULL CHECK (water_level_cm >= 0),
                flooded_area_sqkm DOUBLE PRECISION NOT NULL CHECK (flooded_area_sqkm >= 0)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS incident_earthquakes (
                incident_id VARCHAR(36) PRIMARY KEY REFERENCES incidents(id) ON DELETE CASCADE,
                magnitude DOUBLE PRECISION NOT NULL CHECK (magnitude >= 0 AND magnitude <= 10),
                depth_km DOUBLE PRECISION NOT NULL CHECK (depth_km > 0)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS incident_wildfires (
                incident_id VARCHAR(36) PRIMARY KEY REFERENCES incidents(id) ON DELETE CASCADE,
                wind_speed_kmh DOUBLE PRECISION NOT NULL CHECK (wind_speed_kmh >= 0),
                hotspot_count INT NOT NULL CHECK (hotspot_count >= 0)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS response_units (
                id VARCHAR(36) PRIMARY KEY,
                user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                unit_name VARCHAR(100) NOT NULL,
                unit_type VARCHAR(20) NOT NULL CHECK (CASE WHEN unit_type = 'MEDICAL' THEN 1 WHEN unit_type = 'SAR' THEN 1 WHEN unit_type = 'LOGISTICS' THEN 1 ELSE 0 END = 1),
                status VARCHAR(20) NOT NULL CHECK (CASE WHEN status = 'STANDBY' THEN 1 WHEN status = 'DEPLOYED' THEN 1 WHEN status = 'MAINTENANCE' THEN 1 ELSE 0 END = 1),
                assigned_incident_id VARCHAR(36) REFERENCES incidents(id) ON DELETE SET NULL,
                capacity INT NOT NULL CHECK (capacity > 0),
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """,
            "CREATE INDEX IF NOT EXISTS idx_units_user_created ON response_units(user_id, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_units_assigned_incident ON response_units(assigned_incident_id)"
    );

    private final JdbcHelper jdbcHelper;

    public SchemaInitializer(JdbcHelper jdbcHelper) {
        this.jdbcHelper = jdbcHelper;
    }

    public void initialize() {
        jdbcHelper.withConnection(conn -> {
            try (Statement stmt = conn.createStatement()) {
                for (String ddl : DDL_STATEMENTS) {
                    stmt.addBatch(ddl);
                }
                stmt.addBatch("ALTER TABLE users ALTER COLUMN password_hash SET DATA TYPE VARCHAR(255)");
                stmt.executeBatch();
            }
            return null;
        });
    }
}
