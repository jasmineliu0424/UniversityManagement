package org.management.migration;

import java.util.List;

/**
 * =========================================================================
 * <p>
 * STUDENT EDIT SECTION
 * <p>
 * =========================================================================
 * <p>
 * Update the metadata below to match your V2-V5 migrations.
 * This configuration tells the validator what tables, columns,
 * and relationships to expect in your final normalized schema.
 * <p>
 * WHEN TO UPDATE THIS:
 * - After completing V5 migration
 * <p>
 * WHAT TO CONFIGURE:
 * <p>
 * 1. Schema Name: The database schema where your tables live
 * <p>
 * 2. Tables: List each table with its important columns
 * <p>- Ensure table names match exactly with the database schema
 * <p>- Include all columns required for validation
 * <p>
 * 3. Foreign Keys: Define relationships between tables
 * Examples:
 * <pre>
 *    <pre>
 *    // Single-column foreign key
 *    .foreignKey(
 *        "Student",
 *        List.of("DEPT_CODE"),
 *        "Department",
 *        List.of("DEPT_CODE")
 *    );
 *
 *    // Composite foreign key (multiple columns)
 *    .foreignKey(
 *        "Enrollment",
 *        List.of("STUDENT_ID", "SECTION_ID"),
 *        "Section",
 *        List.of("STUDENT_ID", "SECTION_ID")
 *    );
 *    </pre>
 * <p>
 * VALIDATION CHECKS:
 * <p>  - Tables exist and contain data
 * <p>  - Declared columns exist in tables
 * <p>  - Primary keys are defined
 * <p>  - Foreign keys exist and have no orphan records
 * <p>  - No multi-valued attributes (1NF violation)
 * <p>  - No partial dependencies on composite keys (2NF violation)
 * <p>  - No transitive dependencies (3NF violation)
 * <p>  - All tables referenced in foreign keys must exist
 * <p>  - All declared columns must be atomic (indivisible values)
 * <p>
 * ============================================================
 */
public final class MetadataConfig {

  private MetadataConfig() {
  }

  /**
   * Build the metadata configuration for your normalized schema.
   * 
   * UPDATE THIS METHOD with your final table structure.
   */
  public static ValidationMetadata buildMetadata() {
    return ValidationMetadata.builder()
        // Schema name created by V1 and used by V2-V5
        .schemaName("course_registration_init")

        // TODO: Define tables and columns
        .table("Department", "DEPT_CODE", "DEPT_NAME")
        .table("Student", "NAME", "ADDRESS", "COURSES_REGISTERED", "STUDENT_HOME_DEPARTMENT")
        .table("Professor", "PROFESSOR_ID", "NAME", "DEPT_CODE", "EMPLOYMENT_TYPE", "EMAIL", "ANNUAL_SALARY",
            "HOURLY_RATE")

        // TODO: Define foreign key relationships
        .foreignKey("Student", List.of("STUDENT_HOME_DEPARTMENT"), "Department", List.of("DEPT_CODE"))
        .foreignKey("Professor", List.of("DEPT_CODE"), "Department", List.of("DEPT_CODE"))

        .build();

  }
}
