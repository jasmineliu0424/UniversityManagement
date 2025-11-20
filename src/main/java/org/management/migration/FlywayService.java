package org.management.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.output.MigrateResult;

import java.util.Arrays;

/**
 * ============================================================
 * <p>
 *     DO NOT MODIFY THIS FILE
 * ============================================================
 */

final class FlywayService {

  private final Flyway flyway;
  private final String url;
  private final String user;

  FlywayService(String url, String user, String password) {
    this.url = url;
    this.user = user;
    this.flyway = Flyway.configure()
        .dataSource(url, user, password)
        .locations("classpath:db/migration")
        .cleanDisabled(false)
        .load();
  }

  void printConfigurationSummary() {
    System.out.println("  - DataSource: " + url + " (user=" + user + ")");
    System.out.println("  - Locations: " + Arrays.toString(flyway.getConfiguration().getLocations()));
  }

  void printStatus() {
    MigrationInfo[] migrations = flyway.info().all();

    if (migrations.length == 0) {
      System.out.println("  No migrations found.");
      return;
    }

    System.out.println("  " + "-".repeat(76));
    System.out.println("  | Version | Description                          | State      | Installed On |");
    System.out.println("  " + "-".repeat(76));

    for (MigrationInfo info : migrations) {
      String version = info.getVersion() != null ? info.getVersion().toString() : "N/A";
      String description = info.getDescription();
      String state = info.getState().getDisplayName();
      String installed = info.getInstalledOn() != null ? info.getInstalledOn().toString() : "Not installed";

      System.out.printf("  | %-7s | %-36s | %-10s | %-12s |%n",
          version,
          truncate(description, 36),
          state,
          truncate(installed, 12));
    }

    System.out.println("  " + "-".repeat(76));
  }

  MigrateResult migrate() {
    try {
      return flyway.migrate();
    } catch (Exception e) {
      System.err.println("✗ Migration failed: " + e.getMessage());
      e.printStackTrace();
      return null;
    }
  }

  private String truncate(String str, int length) {
    if (str == null) {
      return "";
    }
    return str.length() > length ? str.substring(0, length - 3) + "..." : str;
  }
}
