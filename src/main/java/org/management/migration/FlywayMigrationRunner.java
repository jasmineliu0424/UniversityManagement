package org.management.migration;

import org.flywaydb.core.api.output.MigrateResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/**
 * ============================================================
 * <p>DO NOT MODIFY THIS FILE
 * ============================================================
 * <p>
 * 
 * TO UPDATE METADATA: Edit MetadataConfig.java instead
 * <p>
 * ============================================================
 */

public class FlywayMigrationRunner {

    private static final String DB_URL = "jdbc:h2:mem:universitydb;DB_CLOSE_DELAY=-1;MODE=REGULAR";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";
    private static final String DEFAULT_EXPORT_PATH = "src/main/resources/sql/db-init-migration.sql";
    private static final String EXPORT_SCHEMA_NAME = "course_registration_normalized";

    private static final ValidationMetadata METADATA = MetadataConfig.buildMetadata();

    public static void main(String[] args) {
        new Runner(METADATA).run();
    }

    private static final class Runner {
        private final ValidationMetadata metadata;
        private final FlywayService flywayService;
        private final SchemaValidator schemaValidator;
        private final SqlExporter exporter;

        Runner(ValidationMetadata metadata) {
            this.metadata = Objects.requireNonNull(metadata, "metadata");
            this.flywayService = new FlywayService(DB_URL, DB_USER, DB_PASSWORD);
            this.schemaValidator = new SchemaValidator(metadata);
            this.exporter = new SqlExporter(metadata, EXPORT_SCHEMA_NAME, DEFAULT_EXPORT_PATH, DB_URL, DB_USER,
                    DB_PASSWORD);
        }

        void run() {
            printBanner();

            System.out.println("Step 1: Configuring Flyway...");
            flywayService.printConfigurationSummary();

            System.out.println("\nStep 2: Checking current migration status...");
            flywayService.printStatus();

            System.out.println("\nStep 3: Running migrations...");
            MigrateResult migrateResult = flywayService.migrate();
            if (migrateResult != null) {
                System.out.println("✓ Migration successful!");
                System.out.println("  - Migrations executed: " + migrateResult.migrationsExecuted);
                System.out.println("  - Target version: " + migrateResult.targetSchemaVersion);
                System.out.println("  - Database: " + migrateResult.database);
            }

            System.out.println("\nStep 4: Updated migration status:");
            flywayService.printStatus();

            System.out.println("\nStep 5: Verifying migration with metadata-driven checks...");
            SchemaValidator.SchemaValidationResult validationResult = verifySchema();
            String exportSchema = validationResult != null && validationResult.getSchema() != null
                    ? validationResult.getSchema()
                    : metadata.getSchemaName().orElse(null);

            System.out.println("\nStep 6: Exporting normalized database to SQL file...");
            exporter.export(exportSchema);

            printFooter();
        }

        private SchemaValidator.SchemaValidationResult verifySchema() {
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                SchemaValidator.SchemaValidationResult result = schemaValidator.validate(conn);
                if (result != null && result.isSuccess()) {
                    System.out.println("\n  ✓✓✓ ALL CONFIGURED CHECKS PASSED ✓✓✓");
                } else {
                    System.out.println("\n  ✗ Some schema checks failed. Review details above.");
                }
                return result;
            } catch (SQLException e) {
                System.err.println("  ✗ Error running metadata-driven validation: " + e.getMessage());
                e.printStackTrace();
                return null;
            }
        }

        private void printBanner() {
            System.out.println("=".repeat(80));
            System.out.println("FLYWAY MIGRATION RUNNER - UniversityManagement");
            System.out.println("Implementation-Agnostic Third Normal Form (3NF) Validation");
            System.out.println("=".repeat(80));
            System.out.println();
        }

        private void printFooter() {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("MIGRATION COMPLETE!");
            System.out.println("=".repeat(80));
        }
    }
}
