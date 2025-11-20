package org.management.persistency;

import org.management.normalized.college.NormalizedDepartment;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;

// Simulates a normalized repository using plain JDBC and an in-memory H2 database.
public class NormalizedRepository {

    private final DataSource dataSource;
    private final String sqlFile;

    public NormalizedRepository() {
        this("sql/db-init-normalized.sql");
    }

    public NormalizedRepository(String sqlFile) {
        this.sqlFile = sqlFile;
        this.dataSource = h2DataSource();
        initDatabase();
    }

    private static DataSource h2DataSource() {
        final String url = "jdbc:h2:mem:normalized_db;DB_CLOSE_DELAY=-1;" +
                "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE";

        return new DataSource() {
            public Connection getConnection() throws SQLException {
                return DriverManager.getConnection(url, "sa", "");
            }

            public Connection getConnection(String u, String p) throws SQLException {
                return getConnection();
            }

            public <T> T unwrap(Class<T> iface) {
                throw new UnsupportedOperationException();
            }

            public boolean isWrapperFor(Class<?> iface) {
                return false;
            }

            public java.io.PrintWriter getLogWriter() {
                return null;
            }

            public void setLogWriter(java.io.PrintWriter out) {
            }

            public int getLoginTimeout() {
                return 0;
            }

            public void setLoginTimeout(int seconds) {
            }

            public Logger getParentLogger() {
                return Logger.getGlobal();
            }
        };
    }

    // --- Helpers ---

    /**
     * Returns all departments, each with its students and professors populated.
     */
    public List<NormalizedDepartment> fetchDepartmentsWithStudentsAndProfessors() {
        // TODO: Implement this method to fetch data from the normalized schema
        return null;
    }

    private void initDatabase() {
        // Run your SQL script (placed on classpath as /db-init-migration.sql)
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                // H2 PG-mode folds unquoted identifiers to lowercase; your script sets schema:
                runSqlScript(st, sqlFile);
            }
            conn.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    private void runSqlScript(Statement st, String classpathResource) throws Exception {
        // classpathResource should be like "sql/db-init-migration.sql" (no leading
        // slash)
        InputStream in = null;

        // 1) Preferred: context classloader (works well in tests and IDEs)
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl != null) {
            in = cl.getResourceAsStream(classpathResource);
        }

        // 2) Fallback: relative to this class, but from classpath root (add leading
        // slash)
        if (in == null) {
            in = NormalizedRepository.class.getResourceAsStream("/" + classpathResource);
        }

        if (in == null) {
            throw new IllegalArgumentException("Resource not found on classpath: " + classpathResource
                    + " (expected under src/main/resources/" + classpathResource + ")");
        }

        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("--") || trimmed.isEmpty())
                    continue;
                sb.append(line).append('\n');
            }
            for (String raw : sb.toString().split(";")) {
                String sql = raw.trim();
                if (!sql.isEmpty()) {
                    st.addBatch(sql);
                }
            }
            st.executeBatch();
        }
    }
}
