package org.management.migration;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ============================================================
 * <p> DO NOT MODIFY THIS FILE
 * <p>
 * ============================================================
 */

final class SchemaValidator {

  private static final List<String> MULTI_VALUE_INDICATORS = List.of("LIST", "ARRAY", "MULTIPLE", "COURSES",
      "ADDRESSES", "VALUES");
  private static final List<String> DEFAULT_DELIMITERS = List.of(",", ";", "|");

  private final ValidationMetadata metadata;

  SchemaValidator(ValidationMetadata metadata) {
    this.metadata = Objects.requireNonNull(metadata, "metadata");
  }

  SchemaValidationResult validate(Connection conn) throws SQLException {
    try (Statement stmt = conn.createStatement()) {
      String schema = resolveSchema(conn, stmt);
      if (schema == null) {
        System.err.println("  ✗ Unable to resolve schema for validation");
        return new SchemaValidationResult(false, null);
      }

      System.out.println("  Using schema: " + schema);
      SqlToolkit.setSchema(stmt, schema);

      Map<String, TableSnapshot> snapshots = loadSnapshots(conn, schema);

      // Track confirmed violations vs heuristic warnings
      boolean hasConfirmedViolations = false;
      boolean hasHeuristicWarnings = false;

      // Basic schema structure checks
      boolean structureValid = enforceTablePresence(snapshots);
      hasConfirmedViolations |= !structureValid;

      // 1NF Validation: Atomic values only
      NormalizationCheckResult nfResult1 = check1NF(conn, snapshots);
      hasConfirmedViolations |= nfResult1.hasConfirmedViolations;
      hasHeuristicWarnings |= nfResult1.hasHeuristicWarnings;

      // 2NF Validation: No partial dependencies (requires 1NF + proper keys)
      NormalizationCheckResult nfResult2 = check2NF(conn, snapshots);
      hasConfirmedViolations |= nfResult2.hasConfirmedViolations;
      hasHeuristicWarnings |= nfResult2.hasHeuristicWarnings;

      // 3NF Validation: No transitive dependencies (requires 2NF)
      NormalizationCheckResult nfResult3 = check3NF(conn, snapshots);
      hasConfirmedViolations |= nfResult3.hasConfirmedViolations;
      hasHeuristicWarnings |= nfResult3.hasHeuristicWarnings;

      boolean overallSuccess = structureValid && !hasConfirmedViolations;

      if (hasHeuristicWarnings && !hasConfirmedViolations) {
        System.out.println("\n  ⚠ Schema has potential issues that should be reviewed");
      }

      return new SchemaValidationResult(overallSuccess, schema);
    }
  }

  private static class NormalizationCheckResult {
    boolean hasConfirmedViolations;
    boolean hasHeuristicWarnings;

    NormalizationCheckResult(boolean hasConfirmedViolations, boolean hasHeuristicWarnings) {
      this.hasConfirmedViolations = hasConfirmedViolations;
      this.hasHeuristicWarnings = hasHeuristicWarnings;
    }
  }

  /**
   * 1NF Check: First Normal Form - All attributes must contain atomic
   * (indivisible) values
   */
  private NormalizationCheckResult check1NF(Connection conn, Map<String, TableSnapshot> snapshots)
      throws SQLException {
    boolean hasConfirmedViolations = false;
    boolean hasHeuristicWarnings = false;

    System.out.println("\n  1NF Validation: Atomic Values Only");
    System.out.println("  " + "-".repeat(70));

    for (TableSnapshot snapshot : snapshots.values()) {
      if (snapshot.rowCount == 0) {
        continue;
      }

      for (ColumnInfo column : snapshot.columns.values()) {
        // CONFIRMED: Array/collection types are definite 1NF violations
        if (isArrayType(column)) {
          System.out.printf("  ✗ %-25s.%-20s: ARRAY type violates 1NF%n",
              snapshot.name, column.name);
          System.out.printf("    Fix: Create separate table for array elements%n");
          hasConfirmedViolations = true;
          continue;
        }

        if (!isTextual(column)) {
          continue;
        }

        // CONFIRMED: Column name clearly indicates multiple values
        boolean hasMultiValueName = MULTI_VALUE_INDICATORS.stream()
            .anyMatch(indicator -> column.name.contains(indicator));

        // Check if data contains delimiters
        boolean hasDelimitedData = containsListLikeData(conn, snapshot.name, column.name, DEFAULT_DELIMITERS);

        if (hasMultiValueName && hasDelimitedData) {
          // Both name and data confirm this is multi-valued
          System.out.printf("  ✗ %-25s.%-20s: Multi-valued column violates 1NF%n",
              snapshot.name, column.name);
          String sample = getSampleWithDelimiter(conn, snapshot.name, column.name, DEFAULT_DELIMITERS);
          if (sample != null) {
            System.out.printf("    Example: \"%s\"%n", truncate(sample, 60));
          }
          System.out.printf("    Fix: Create junction table or separate table%n");
          hasConfirmedViolations = true;
        } else if (hasDelimitedData) {
          // Data has delimiters but name doesn't suggest it - could be legitimate text
          System.out.printf("  ⚠ %-25s.%-20s: Contains delimiter characters%n",
              snapshot.name, column.name);
          String sample = getSampleWithDelimiter(conn, snapshot.name, column.name, DEFAULT_DELIMITERS);
          if (sample != null) {
            System.out.printf("    Example: \"%s\"%n", truncate(sample, 60));
            System.out.printf("    Review: If comma-separated list, violates 1NF%n");
          }
          hasHeuristicWarnings = true;
        }
      }
    }

    if (!hasConfirmedViolations && !hasHeuristicWarnings) {
      System.out.println("  ✓ All columns contain atomic values (1NF satisfied)");
    } else if (hasConfirmedViolations) {
      System.out.println("\n  ✗ 1NF VIOLATIONS FOUND - Resolve multi-valued attributes");
    }

    return new NormalizationCheckResult(hasConfirmedViolations, hasHeuristicWarnings);
  }

  /**
   * 2NF Check: Second Normal Form - No partial dependencies on composite primary
   * keys
   */
  private NormalizationCheckResult check2NF(Connection conn, Map<String, TableSnapshot> snapshots)
      throws SQLException {
    boolean hasConfirmedViolations = false;
    boolean hasHeuristicWarnings = false;

    System.out.println("\n  2NF Validation: No Partial Dependencies");
    System.out.println("  " + "-".repeat(70));

    for (TableSnapshot snapshot : snapshots.values()) {
      if (snapshot.rowCount == 0) {
        continue;
      }

      // Check if table has a primary key
      if (snapshot.primaryKey.isEmpty()) {
        System.out.printf("  ⚠ %-25s: No primary key - cannot evaluate 2NF%n", snapshot.name);
        hasHeuristicWarnings = true;
        continue;
      }

      // 2NF only applies to tables with composite keys
      if (snapshot.primaryKey.size() == 1) {
        System.out.printf("  ✓ %-25s: Single-column PK - 2NF automatically satisfied%n", snapshot.name);
        continue;
      }

      // For composite keys, check for partial dependencies
      Set<String> keyColumns = new HashSet<>(snapshot.primaryKey);
      Set<String> nonKeyColumns = new HashSet<>(snapshot.columns.keySet());
      nonKeyColumns.removeAll(keyColumns);

      if (nonKeyColumns.isEmpty()) {
        System.out.printf("  ✓ %-25s: No non-key columns - 2NF satisfied%n", snapshot.name);
        continue;
      }

      // HEURISTIC: Check for naming patterns suggesting partial dependencies
      boolean suspiciousPattern = false;
      for (String pkCol : snapshot.primaryKey) {
        String pkPrefix = extractPrefix(pkCol); // e.g., "student" from "student_id"
        for (String nonKeyCol : nonKeyColumns) {
          if (nonKeyCol.toUpperCase().startsWith(pkPrefix.toUpperCase()) && !nonKeyCol.equals(pkCol)) {
            System.out.printf("  ⚠ %-25s.%-20s: May depend only on %s (partial dependency?)%n",
                snapshot.name, nonKeyCol, pkCol);
            System.out.printf("    Review: Does %s depend on the entire PK %s?%n",
                nonKeyCol, snapshot.primaryKey);
            suspiciousPattern = true;
            hasHeuristicWarnings = true;
          }
        }
      }

      if (!suspiciousPattern) {
        System.out.printf("  ✓ %-25s: No obvious partial dependencies detected%n", snapshot.name);
      }
    }

    if (!hasConfirmedViolations && !hasHeuristicWarnings) {
      System.out.println("  ✓ No partial dependencies detected (2NF satisfied)");
    }

    return new NormalizationCheckResult(hasConfirmedViolations, hasHeuristicWarnings);
  }

  /**
   * 3NF Check: Third Normal Form - No transitive dependencies
   */
  private NormalizationCheckResult check3NF(Connection conn, Map<String, TableSnapshot> snapshots)
      throws SQLException {
    boolean hasConfirmedViolations = false;
    boolean hasHeuristicWarnings = false;

    System.out.println("\n  3NF Validation: No Transitive Dependencies");
    System.out.println("  " + "-".repeat(70));

    // Check if all tables have primary keys (prerequisite for 3NF)
    boolean allTablesHavePrimaryKeys = true;
    for (TableSnapshot snapshot : snapshots.values()) {
      if (snapshot.primaryKey.isEmpty() && snapshot.rowCount > 0) {
        allTablesHavePrimaryKeys = false;
      }
    }

    if (!allTablesHavePrimaryKeys) {
      System.out.println("  ⚠ Cannot fully evaluate 3NF: some tables lack primary keys");
      hasHeuristicWarnings = true;
    }

    for (TableSnapshot snapshot : snapshots.values()) {
      if (snapshot.rowCount == 0) {
        continue;
      }

      if (snapshot.primaryKey.isEmpty()) {
        continue; // Already reported in 2NF check
      }

      Set<String> keyColumns = new HashSet<>(snapshot.primaryKey);

      // Add foreign key columns to the key set (they're part of the identifier)
      for (ForeignKeyDetail fk : snapshot.foreignKeys) {
        keyColumns.addAll(fk.sourceColumns);
      }

      // CONFIRMED VIOLATION: Redundant copies of data from referenced tables
      for (ForeignKeyDetail fk : snapshot.foreignKeys) {
        TableSnapshot targetSnapshot = snapshots.get(fk.targetTable);
        if (targetSnapshot == null) {
          continue;
        }

        Set<String> targetNonKeys = new HashSet<>(targetSnapshot.columns.keySet());
        targetNonKeys.removeAll(targetSnapshot.primaryKey);

        for (String targetColumn : targetNonKeys) {
          // Check if this table has a column with same name as target's non-key column
          if (snapshot.columns.containsKey(targetColumn) && !keyColumns.contains(targetColumn)) {
            // Verify the values actually mirror each other (confirmed redundancy)
            if (mirrorsReferencedAttribute(conn, snapshot, fk, targetSnapshot, targetColumn)) {
              System.out.printf("  ✗ %-25s.%-20s: Redundant copy from %s.%s (violates 3NF)%n",
                  snapshot.name, targetColumn, targetSnapshot.name, targetColumn);
              System.out.printf("    Fix: Remove %s from %s (access via FK to %s)%n",
                  targetColumn, snapshot.name, targetSnapshot.name);
              hasConfirmedViolations = true;
            }
          }
        }
      }
    }

    if (!allTablesHavePrimaryKeys) {
      System.out.println("  ✗ Schema cannot be in 3NF without primary keys on all tables");
      hasConfirmedViolations = true;
    } else if (!hasConfirmedViolations && !hasHeuristicWarnings) {
      System.out.println("  ✓ No transitive dependencies detected");
      System.out.println("  ✓ Schema appears to be in 3NF");
    } else if (hasConfirmedViolations) {
      System.out.println("\n  ✗ 3NF VIOLATIONS FOUND - Remove redundant transitive dependencies");
    }

    return new NormalizationCheckResult(hasConfirmedViolations, hasHeuristicWarnings);
  }

  private boolean enforceTablePresence(Map<String, TableSnapshot> snapshots) {
    boolean success = true;
    System.out.println("\n  Table Presence & Column Coverage");
    System.out.println("  " + "-".repeat(70));

    for (ValidationMetadata.TableSpec tableSpec : metadata.getTables()) {
      String tableName = tableSpec.getNameUpper();
      TableSnapshot snapshot = snapshots.get(tableName);
      if (snapshot == null) {
        System.out.printf("  ✗ %-25s: missing%n", tableSpec.getName());
        success = false;
        continue;
      }

      // Check if table is empty (likely indicates incomplete data migration)
      if (snapshot.rowCount == 0) {
        System.out.printf("  ⚠ %-25s: table exists but is EMPTY (data migration incomplete?)%n", snapshot.name);
        success = false;
      } else {
        System.out.printf("  ✓ %-25s: exists with %d row(s)%n", snapshot.name, snapshot.rowCount);
      }

      Set<String> actualColumns = snapshot.columns.keySet();
      for (String expectedColumn : tableSpec.getColumns()) {
        if (!actualColumns.contains(expectedColumn)) {
          System.out.printf("  ✗ %-25s: missing expected column %s%n", snapshot.name, expectedColumn);
          success = false;
        }
      }
    }

    return success;
  }

  private boolean isArrayType(ColumnInfo column) {
    String type = column.typeName.toUpperCase(Locale.ROOT);
    return type.contains("ARRAY") || type.endsWith("[]");
  }

  private boolean isTextual(ColumnInfo column) {
    String type = column.typeName.toUpperCase(Locale.ROOT);
    return type.contains("CHAR") || type.contains("CLOB") || type.contains("TEXT")
        || type.contains("VARCHAR") || type.contains("STRING");
  }

  private String extractPrefix(String columnName) {
    // Extract prefix before common suffixes like _id, _code, _key, etc.
    String upper = columnName.toUpperCase(Locale.ROOT);
    String[] commonSuffixes = { "_ID", "_CODE", "_KEY", "_NO", "_NUMBER" };

    for (String suffix : commonSuffixes) {
      if (upper.endsWith(suffix)) {
        return columnName.substring(0, columnName.length() - suffix.length());
      }
    }
    return columnName;
  }

  private Map<String, TableSnapshot> loadSnapshots(Connection conn, String schema) throws SQLException {
    Map<String, TableSnapshot> snapshots = new LinkedHashMap<>();
    DatabaseMetaData meta = conn.getMetaData();
    String schemaPattern = schema.toUpperCase(Locale.ROOT);

    try (ResultSet tables = meta.getTables(null, schemaPattern, null, new String[] { "TABLE" })) {
      while (tables.next()) {
        String tableName = tables.getString("TABLE_NAME");
        if (tableName != null && !tableName.toUpperCase(Locale.ROOT).startsWith("FLYWAY")) {
          TableSnapshot snapshot = createSnapshot(conn, meta, schemaPattern, tableName);
          snapshots.put(snapshot.name, snapshot);
        }
      }
    }
    return snapshots;
  }

  private TableSnapshot createSnapshot(Connection conn, DatabaseMetaData meta, String schema, String tableName)
      throws SQLException {
    String tableNameUpper = tableName.toUpperCase(Locale.ROOT);
    Map<String, ColumnInfo> columns = new LinkedHashMap<>();

    try (ResultSet columnRs = meta.getColumns(null, schema, tableNameUpper, null)) {
      while (columnRs.next()) {
        String columnName = columnRs.getString("COLUMN_NAME").toUpperCase(Locale.ROOT);
        String typeName = columnRs.getString("TYPE_NAME");
        int size = columnRs.getInt("COLUMN_SIZE");
        boolean nullable = "YES".equalsIgnoreCase(columnRs.getString("IS_NULLABLE"));
        boolean autoIncrement = "YES".equalsIgnoreCase(columnRs.getString("IS_AUTOINCREMENT"));
        columns.put(columnName, new ColumnInfo(columnName, typeName, size, nullable, autoIncrement));
      }
    }

    List<String> primaryKey = new ArrayList<>();
    try (ResultSet pkRs = meta.getPrimaryKeys(null, schema, tableNameUpper)) {
      Map<Short, String> pkOrdered = new HashMap<>();
      while (pkRs.next()) {
        short seq = pkRs.getShort("KEY_SEQ");
        String columnName = pkRs.getString("COLUMN_NAME").toUpperCase(Locale.ROOT);
        pkOrdered.put(seq, columnName);
      }
      primaryKey = pkOrdered.entrySet().stream()
          .sorted(Map.Entry.comparingByKey())
          .map(Map.Entry::getValue)
          .collect(Collectors.toList());
    }

    Map<String, ForeignKeyDetail> fkDetails = new LinkedHashMap<>();
    try (ResultSet fkRs = meta.getImportedKeys(null, schema, tableNameUpper)) {
      while (fkRs.next()) {
        String fkName = Optional.ofNullable(fkRs.getString("FK_NAME"))
            .orElse(tableNameUpper + "_FK_" + fkRs.getString("KEY_SEQ"));
        String targetTable = fkRs.getString("PKTABLE_NAME").toUpperCase(Locale.ROOT);
        String sourceColumn = fkRs.getString("FKCOLUMN_NAME").toUpperCase(Locale.ROOT);
        String targetColumn = fkRs.getString("PKCOLUMN_NAME").toUpperCase(Locale.ROOT);
        int sequence = Math.max(1, fkRs.getInt("KEY_SEQ"));

        ForeignKeyDetail detail = fkDetails.computeIfAbsent(fkName,
            k -> new ForeignKeyDetail(fkName, tableNameUpper, targetTable));

        ensureCapacity(detail.sourceColumns, sequence);
        ensureCapacity(detail.targetColumns, sequence);
        detail.sourceColumns.set(sequence - 1, sourceColumn);
        detail.targetColumns.set(sequence - 1, targetColumn);
      }
    }

    fkDetails.values().forEach(detail -> {
      detail.sourceColumns.removeIf(Objects::isNull);
      detail.targetColumns.removeIf(Objects::isNull);
    });

    long rowCount = countRows(conn, tableNameUpper);
    return new TableSnapshot(tableNameUpper, columns, primaryKey, new ArrayList<>(fkDetails.values()), rowCount);
  }

  private long countRows(Connection conn, String tableName) throws SQLException {
    String sql = "SELECT COUNT(*) FROM " + SqlToolkit.quote(tableName);
    try (PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery()) {
      return rs.next() ? rs.getLong(1) : 0L;
    }
  }

  private boolean containsListLikeData(Connection conn, String tableName, String columnName, List<String> delimiters)
      throws SQLException {
    for (String delimiter : delimiters) {
      String sql = "SELECT 1 FROM " + SqlToolkit.quote(tableName) + " WHERE " + SqlToolkit.quote(columnName)
          + " IS NOT NULL AND " + SqlToolkit.quote(columnName) + " LIKE ? LIMIT 1";
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, "%" + delimiter + "%");
        try (ResultSet rs = ps.executeQuery()) {
          if (rs.next()) {
            return true;
          }
        }
      }
    }
    return false;
  }

  private String getSampleWithDelimiter(Connection conn, String tableName, String columnName, List<String> delimiters)
      throws SQLException {
    for (String delimiter : delimiters) {
      String sql = "SELECT " + SqlToolkit.quote(columnName) + " FROM " + SqlToolkit.quote(tableName)
          + " WHERE " + SqlToolkit.quote(columnName) + " IS NOT NULL AND "
          + SqlToolkit.quote(columnName) + " LIKE ? LIMIT 1";
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, "%" + delimiter + "%");
        try (ResultSet rs = ps.executeQuery()) {
          if (rs.next()) {
            return rs.getString(1);
          }
        }
      }
    }
    return null;
  }

  private String truncate(String str, int maxLength) {
    if (str == null) {
      return "";
    }
    return str.length() > maxLength ? str.substring(0, maxLength - 3) + "..." : str;
  }

  private boolean mirrorsReferencedAttribute(Connection conn, TableSnapshot sourceSnapshot,
      ForeignKeyDetail fk, TableSnapshot targetSnapshot, String targetColumn) throws SQLException {
    List<String> joinConditions = new ArrayList<>();
    for (int i = 0; i < fk.sourceColumns.size(); i++) {
      joinConditions.add("s." + SqlToolkit.quote(fk.sourceColumns.get(i)) + " = "
          + "t." + SqlToolkit.quote(fk.targetColumns.get(i)));
    }
    String sql = "SELECT 1 FROM " + SqlToolkit.quote(sourceSnapshot.name) + " s JOIN "
        + SqlToolkit.quote(targetSnapshot.name) + " t ON " + String.join(" AND ", joinConditions)
        + " WHERE s." + SqlToolkit.quote(targetColumn) + " IS NOT NULL"
        + " AND t." + SqlToolkit.quote(targetColumn) + " IS NOT NULL"
        + " AND s." + SqlToolkit.quote(targetColumn) + " <> t." + SqlToolkit.quote(targetColumn)
        + " LIMIT 1";
    try (PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery()) {
      return !rs.next();
    }
  }

  private void ensureCapacity(List<String> list, int sequence) {
    while (list.size() < sequence) {
      list.add(null);
    }
  }

  private String resolveSchema(Connection conn, Statement stmt) throws SQLException {
    if (metadata.getSchemaName().isPresent()) {
      Optional<String> schema = findSchema(conn, metadata.getSchemaName().get());
      if (schema.isPresent()) {
        return schema.get();
      }
      System.out.println("  ⚠ Schema '" + metadata.getSchemaName().get() + "' not found; attempting discovery.");
    }

    for (ValidationMetadata.TableSpec table : metadata.getTables()) {
      Optional<String> schema = findSchemaByTable(conn, table.getNameUpper());
      if (schema.isPresent()) {
        return schema.get();
      }
    }
    return null;
  }

  private Optional<String> findSchema(Connection conn, String schemaName) throws SQLException {
    String sql = "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE UPPER(SCHEMA_NAME) = ?";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, schemaName.toUpperCase(Locale.ROOT));
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return Optional.of(rs.getString(1));
        }
      }
    }
    return Optional.empty();
  }

  private Optional<String> findSchemaByTable(Connection conn, String tableName) throws SQLException {
    String sql = "SELECT TABLE_SCHEMA FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_NAME) = ? LIMIT 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, tableName.toUpperCase(Locale.ROOT));
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return Optional.of(rs.getString(1));
        }
      }
    }
    return Optional.empty();
  }

  static final class SchemaValidationResult {
    private final boolean success;
    private final String schema;

    SchemaValidationResult(boolean success, String schema) {
      this.success = success;
      this.schema = schema;
    }

    boolean isSuccess() {
      return success;
    }

    String getSchema() {
      return schema;
    }
  }

  static final class TableSnapshot {
    private final String name;
    private final Map<String, ColumnInfo> columns;
    private final List<String> primaryKey;
    private final List<ForeignKeyDetail> foreignKeys;
    private final long rowCount;

    private TableSnapshot(String name, Map<String, ColumnInfo> columns,
        List<String> primaryKey, List<ForeignKeyDetail> foreignKeys, long rowCount) {
      this.name = name;
      this.columns = columns;
      this.primaryKey = primaryKey;
      this.foreignKeys = foreignKeys;
      this.rowCount = rowCount;
    }
  }

  static final class ColumnInfo {
    private final String name;
    private final String typeName;
    private final int size;
    private final boolean nullable;
    private final boolean autoIncrement;

    private ColumnInfo(String name, String typeName, int size, boolean nullable, boolean autoIncrement) {
      this.name = name;
      this.typeName = typeName;
      this.size = size;
      this.nullable = nullable;
      this.autoIncrement = autoIncrement;
    }
  }

  static final class ForeignKeyDetail {
    private final String name;
    private final String sourceTable;
    private final String targetTable;
    private final List<String> sourceColumns = new ArrayList<>();
    private final List<String> targetColumns = new ArrayList<>();

    private ForeignKeyDetail(String name, String sourceTable, String targetTable) {
      this.name = name;
      this.sourceTable = sourceTable;
      this.targetTable = targetTable;
    }
  }
}
