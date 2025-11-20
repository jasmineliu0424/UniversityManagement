# Data Migration Using Flyway — Assignment

## 1. 🎯 Objective

In this assignment, you will refactor a **legacy, denormalized university database** into a **fully normalized relational schema** and implement a **Flyway-based migration pipeline** that transforms, validates, and finalizes the new design.

By the end of this assignment, you will be able to:

- Identify schema problems and design a correct **3NF schema**.
- Write **incremental Flyway migrations (V2–V5)** to evolve a database safely.
- Perform **data transformation** and enforce referential integrity.
- Implement a **Java domain layer** aligned with the new schema.
- Validate schema correctness using metadata and runtime validation logic.

---

## 2. ⚙️ Environment Setup

| Component | Description |
|----------|-------------|
| **Database** | H2 in-memory DB: `jdbc:h2:mem:universitydb;DB_CLOSE_DELAY=-1;MODE=REGULAR` |
| **Migration Engine** | Flyway — SQL scripts under `src/main/resources/db/migration` |
| **Build Tool** | Gradle |
| **Legacy Seed Data** | Loaded from `src/main/resources/sql/db-init.sql` (legacy dataset)|

**Your work begins at `V2__...` — do NOT modify the baseline migration.**

---

## 3. 🧭 Migration Pipeline

Your Flyway scripts must be authored in the following order:

### **V2 — Create Normalized Tables**

Define your final **3NF schema**, including:

- Departments
- Students
- Professors
- Any junction/intermediate tables (if needed)
- Proper primary and foreign keys

**IMPORTANT**: This schema must be first drafted in `db-init-normalized.sql`.

---

### **V3 — Migrate Data**

Using SQL, transfer data from the legacy schema into the normalized tables:

- Resolve redundancy
- Deduplicate values where needed
- Maintain referential integrity
- Order inserts properly so FK constraints pass

---

### **V4 — Validation**

Add SQL queries that validate your migration. The script should do row count checks for tables (e.g. Student, Department, Professor, etc.)

For example:

```sql
-- Validate row counts
SELECT 
    'Student count' AS CHECK_NAME,
    (SELECT COUNT(*) FROM LEGACY_STUDENTS) AS LEGACY_COUNT,
    (SELECT COUNT(*) FROM NORMALIZED_STUDENTS) AS NORMALIZED_COUNT;

--- Expected Output (outputQueryResult):
+---------------+--------------+------------------+
| CHECK_NAME    | LEGACY_COUNT | NORMALIZED_COUNT |
+---------------+--------------+------------------+
| Student count | 6            | 6                |
+---------------+--------------+------------------+
```

### **V5 — Cleanup**

Clean all legacy tables and rename normalized tables and foreign keys to final production names. You will need to:
- Drop all legacy tables.
- Rename temporary tables as needed.
- Apply final naming conventions.

---

## 4. 🧩 Java Integration

Review legacy files to understand existing data shapes and expected output before migration.
Review:

- `LegacyMain.java`
- `persistency/LegacyRepository.java`

Implement domain classes under `org.management.normalized`:

- `NormalizedDepartment`
- `NormalizedProfessor`
- `NormalizedStudent`

Ensure each class maps directly to its normalized table, adding additional classes where necessary.

In `NormalizedRepository`, implement the repository method to queries the data using joined SQL queries that read from the normalized schema.:

```java
fetchDepartmentsWithStudentsAndProfessors();
```


After updating metadata (see step below), you can run:

- `FlywayMigrationRunner` to apply migrations (`flywayMigrate`) and validate schema integrity.
- `NormalizedMain`  to execute and print migration summaries.
- Export `db-init-migration.sql`, consumed by the normalized repository during testing.
---

## 5. 🧪 Metadata & Schema Validation

Update `MetadataConfig.java` with:

- Tables
- Columns
- Foreign keys

Extend `SchemaValidator.java` to check:

- Missing tables
- Missing columns
- FK integrity
- Data completeness

---

## 6. 📅 Step-by-Step Roadmap

1. Analyze legacy schema.
2. Design 3NF schema (`db-init-normalized.sql`).
3. Implement V2–V5.
4. Update metadata.
5. Extend validator.
6. Implement normalized domain classes.
7. Implement repository queries.
8. Run the app and verify output.

---

## 7. 📦 Required Deliverables and Submissions

### Required Artifacts
- V2–V5 Flyway migrations
- `db-init-normalized.sql` (Hand-authored sql file defining the final 3NF schema and sample data)
- `db-init-migration.sql`  (exported sql file generated via Flyway.)
- Domain model
- Repository implementation
- Updated metadata + validation logic

### Submission Criteria

- `flywayMigrate` executes without manual intervention.
- All domain and persistence classes compile and run.
- `db-init-migration.sql` loads successfully into the normalized repository.
- Output from `NormalizedMain` shows accurate, normalized summaries.

---

## 8. 💡 Tips

- Insert order matters.
- Validate before cleaning up.
- Metadata must match schema exactly.
- Repository must use joins.

