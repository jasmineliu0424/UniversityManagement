package org.management.migration;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ============================================================
 * DO NOT MODIFY THIS FILE
 * ============================================================
 */

final class SqlToolkit {

  private SqlToolkit() {
  }

  static void setSchema(Statement stmt, String schemaName) throws SQLException {
    String escaped = schemaName.replace("\"", "\"\"");
    if (schemaName.chars().allMatch(ch -> Character.isUpperCase(ch) || Character.isDigit(ch) || ch == '_')) {
      stmt.execute("SET SCHEMA " + schemaName);
    } else {
      stmt.execute("SET SCHEMA \"" + escaped + "\"");
    }
  }

  static String quote(String identifier) {
    return "\"" + identifier.replace("\"", "\"\"") + "\"";
  }

  static List<String> loadPrimaryKey(Connection conn, String schemaName, String tableName) throws SQLException {
    String schemaUpper = schemaName.toUpperCase(Locale.ROOT);
    String tableUpper = tableName.toUpperCase(Locale.ROOT);

    String sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE "
        + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? "
        + "AND CONSTRAINT_NAME IN (SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS "
        + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND CONSTRAINT_TYPE = 'PRIMARY KEY') "
        + "ORDER BY ORDINAL_POSITION";

    List<String> pkColumns = new ArrayList<>();
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, schemaUpper);
      ps.setString(2, tableUpper);
      ps.setString(3, schemaUpper);
      ps.setString(4, tableUpper);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          pkColumns.add(rs.getString("COLUMN_NAME"));
        }
      }
    }
    return pkColumns.stream()
        .map(value -> value != null ? value.toLowerCase(Locale.ROOT) : value)
        .collect(Collectors.toList());
  }

  static List<ForeignKeyDefinition> loadForeignKeys(Connection conn, String schemaName, String tableName)
      throws SQLException {
    DatabaseMetaData meta = conn.getMetaData();
    String schemaUpper = schemaName.toUpperCase(Locale.ROOT);
    String tableUpper = tableName.toUpperCase(Locale.ROOT);

    Map<String, ForeignKeyBuilder> fks = new LinkedHashMap<>();
    try (ResultSet rs = meta.getImportedKeys(null, schemaUpper, tableUpper)) {
      while (rs.next()) {
        String fkName = Optional.ofNullable(rs.getString("FK_NAME"))
            .orElse(tableUpper + "_FK_" + rs.getString("KEY_SEQ"));
        String targetTable = rs.getString("PKTABLE_NAME").toUpperCase(Locale.ROOT);
        String sourceColumn = rs.getString("FKCOLUMN_NAME").toUpperCase(Locale.ROOT);
        String targetColumn = rs.getString("PKCOLUMN_NAME").toUpperCase(Locale.ROOT);
        int seq = Math.max(1, rs.getInt("KEY_SEQ"));

        ForeignKeyBuilder builder = fks.computeIfAbsent(fkName,
            k -> new ForeignKeyBuilder(fkName, targetTable));
        builder.ensureCapacity(seq);
        builder.sourceColumns.set(seq - 1, sourceColumn);
        builder.targetColumns.set(seq - 1, targetColumn);
      }
    }

    return fks.values().stream()
        .map(ForeignKeyBuilder::toDefinition)
        .collect(Collectors.toList());
  }

  static String formatValue(Object value) {
    if (value == null) {
      return "NULL";
    }
    if (value instanceof Number) {
      return value.toString();
    }
    if (value instanceof Boolean) {
      return ((Boolean) value) ? "TRUE" : "FALSE";
    }
    String strValue = value.toString().replace("'", "''");
    return "'" + strValue + "'";
  }

  static final class ForeignKeyDefinition {
    private final String name;
    private final String targetTable;
    private final List<String> sourceColumns;
    private final List<String> targetColumns;

    private ForeignKeyDefinition(String name, String targetTable, List<String> sourceColumns,
        List<String> targetColumns) {
      this.name = name;
      this.targetTable = targetTable;
      this.sourceColumns = List.copyOf(sourceColumns);
      this.targetColumns = List.copyOf(targetColumns);
    }

    String name() {
      return name;
    }

    String targetTable() {
      return targetTable;
    }

    List<String> sourceColumns() {
      return sourceColumns;
    }

    List<String> targetColumns() {
      return targetColumns;
    }
  }

  private static final class ForeignKeyBuilder {
    private final String name;
    private final String targetTable;
    private final List<String> sourceColumns = new ArrayList<>();
    private final List<String> targetColumns = new ArrayList<>();

    private ForeignKeyBuilder(String name, String targetTable) {
      this.name = name;
      this.targetTable = targetTable;
    }

    private void ensureCapacity(int sequence) {
      while (sourceColumns.size() < sequence) {
        sourceColumns.add(null);
        targetColumns.add(null);
      }
    }

    private ForeignKeyDefinition toDefinition() {
      sourceColumns.replaceAll(col -> col != null ? col.toLowerCase(Locale.ROOT) : col);
      targetColumns.replaceAll(col -> col != null ? col.toLowerCase(Locale.ROOT) : col);
      return new ForeignKeyDefinition(name, targetTable, sourceColumns, targetColumns);
    }
  }
}
