package com.arusuvai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Adds the database-level double-booking guard on MySQL when the schema was created by Hibernate
 * instead of database/schema.sql. The guard is a generated column that is non-NULL only for live
 * (PENDING / CONFIRMED) reservations plus a UNIQUE index on it, so two live bookings of the same table
 * starting at the same moment can never both be stored. Idempotent; skipped on other databases.
 */
@Component
@Order(1)
public class DatabaseSafeguards implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSafeguards.class);

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public DatabaseSafeguards(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) {
        try (Connection connection = dataSource.getConnection()) {
            String product = connection.getMetaData().getDatabaseProductName();
            if (!"MySQL".equalsIgnoreCase(product)) {
                log.info("Skipping MySQL double-booking safeguard on {}", product);
                return;
            }
        } catch (Exception e) {
            log.warn("Could not inspect the database: {}", e.getMessage());
            return;
        }
        try {
            Integer existing = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns "
                            + "WHERE table_schema = DATABASE() AND table_name = 'reservations' "
                            + "AND column_name = 'active_slot_key'", Integer.class);
            if (existing != null && existing > 0) {
                return;
            }
            jdbc.execute("ALTER TABLE reservations "
                    + "ADD COLUMN active_slot_key VARCHAR(64) GENERATED ALWAYS AS ("
                    + "CASE WHEN status IN ('PENDING','CONFIRMED') "
                    + "THEN CONCAT(table_id, '-', CAST(reservation_date AS CHAR), '-', CAST(start_time AS CHAR)) "
                    + "ELSE NULL END) STORED, "
                    + "ADD CONSTRAINT uk_res_active_slot UNIQUE (active_slot_key)");
            log.info("Added database-level double-booking safeguard (uk_res_active_slot)");
        } catch (Exception e) {
            // never block start-up; the service-layer row locking still protects against double booking
            log.warn("Could not add the double-booking safeguard automatically ({}). "
                    + "Run database/schema.sql to add it manually.", e.getMessage());
        }
    }
}
