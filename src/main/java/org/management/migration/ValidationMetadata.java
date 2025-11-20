package org.management.migration;

import java.util.*;

/**
 * ============================================================
 * <p>DO NOT MODIFY THIS FILE
 * ============================================================
 */

public final class ValidationMetadata {

  private final String schemaName;
  private final List<TableSpec> tables;
  private final List<ForeignKeySpec> foreignKeys;

  private ValidationMetadata(Builder builder) {
    this.schemaName = builder.schemaName;
    this.tables = List.copyOf(builder.tables);
    this.foreignKeys = List.copyOf(builder.foreignKeys);
  }

  Optional<String> getSchemaName() {
    return Optional.ofNullable(schemaName);
  }

  List<TableSpec> getTables() {
    return tables;
  }

  List<ForeignKeySpec> getForeignKeys() {
    return foreignKeys;
  }

  static Builder builder() {
    return new Builder();
  }

  static final class Builder {
    private String schemaName;
    private final List<TableSpec> tables = new ArrayList<>();
    private final List<ForeignKeySpec> foreignKeys = new ArrayList<>();

    Builder schemaName(String schemaName) {
      this.schemaName = schemaName;
      return this;
    }

    Builder table(String name, String... columns) {
      tables.add(new TableSpec(name, Arrays.asList(columns)));
      return this;
    }

    Builder table(String name, List<String> columns) {
      tables.add(new TableSpec(name, columns));
      return this;
    }

    Builder foreignKey(String fromTable, List<String> fromColumns, String toTable, List<String> toColumns) {
      foreignKeys.add(new ForeignKeySpec(fromTable, fromColumns, toTable, toColumns));
      return this;
    }

    ValidationMetadata build() {
      return new ValidationMetadata(this);
    }
  }

  static final class TableSpec {
    private final String name;
    private final String nameUpper;
    private final List<String> columns;

    private TableSpec(String name, List<String> columns) {
      if (name == null || name.isBlank()) {
        throw new IllegalArgumentException("Table name must be provided");
      }
      this.name = name;
      this.nameUpper = name.toUpperCase(Locale.ROOT);
      this.columns = normalize(columns);
    }

    String getName() {
      return name;
    }

    String getNameUpper() {
      return nameUpper;
    }

    List<String> getColumns() {
      return columns;
    }

    private List<String> normalize(List<String> values) {
      List<String> result = new ArrayList<>(values.size());
      for (String value : values) {
        if (value != null) {
          result.add(value.trim().toUpperCase(Locale.ROOT));
        }
      }
      return List.copyOf(result);
    }
  }

  static final class ForeignKeySpec {
    private final String fromTable;
    private final List<String> fromColumns;
    private final String toTable;
    private final List<String> toColumns;

    private ForeignKeySpec(String fromTable, List<String> fromColumns, String toTable, List<String> toColumns) {
      if (fromTable == null || toTable == null || fromColumns.isEmpty() || toColumns.isEmpty()) {
        throw new IllegalArgumentException("Foreign key specification incomplete");
      }
      this.fromTable = fromTable;
      this.fromColumns = normalize(fromColumns);
      this.toTable = toTable;
      this.toColumns = normalize(toColumns);
    }

    String getFromTable() {
      return fromTable;
    }

    List<String> getFromColumns() {
      return fromColumns;
    }

    String getToTable() {
      return toTable;
    }

    List<String> getToColumns() {
      return toColumns;
    }

    private List<String> normalize(List<String> values) {
      List<String> result = new ArrayList<>(values.size());
      for (String value : values) {
        if (value != null) {
          result.add(value.trim().toUpperCase(Locale.ROOT));
        }
      }
      return List.copyOf(result);
    }
  }
}
