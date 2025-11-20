package org.management.persistency;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.management.legacy.college.Department;
import org.management.legacy.professor.FullTimeProfessor;
import org.management.legacy.professor.PartTimeProfessor;
import org.management.legacy.professor.Professor;
import org.management.legacy.student.Student;

// DO NOT REFACTOR THIS CLASS!!!
// Simulates a legacy repository using plain JDBC and an in-memory H2 database.
public class LegacyRepository {

    private final DataSource dataSource;

    public LegacyRepository() {
        this.dataSource = h2DataSource();
        initDatabase(); // <-- runs db-init.sql
    }

    private static DataSource h2DataSource() {
        final String url = "jdbc:h2:mem:legacy_db;DB_CLOSE_DELAY=-1;" +
                "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE";

        return new javax.sql.DataSource() {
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
    public List<Department> fetchDepartmentsWithStudentsAndProfessors() {
        Map<String, Department> byCode = new LinkedHashMap<>();

        try (Connection conn = dataSource.getConnection()) {
            // Use schema from your SQL file
            try (Statement s = conn.createStatement()) {
                s.execute("SET SCHEMA course_registration_init");
            }

            // 1) Departments
            try (PreparedStatement ps = conn
                    .prepareStatement("select dept_code, dept_name from department order by dept_code")) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String code = rs.getString("dept_code");
                        String name = rs.getString("dept_name");
                        byCode.put(code, new Department(code, name));
                    }
                }
            }

            if (byCode.isEmpty())
                return new ArrayList<>();

            // 2) Students per department
            try (PreparedStatement ps = conn
                    .prepareStatement("select name, address, courses_registered, student_home_department "
                            + "from student where student_home_department = ? " + "order by name")) {
                for (Department d : byCode.values()) {
                    ps.setString(1, d.getCode());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Student st = new Student(rs.getString("name"), rs.getString("address"),
                                    rs.getString("courses_registered"), rs.getString("student_home_department"));
                            d.getStudents().add(st);
                        }
                    }
                }
            }

            // 3) Professors per department (map to FullTime/PartTime)
            try (PreparedStatement ps = conn.prepareStatement(
                    "select professor_id, name, dept_code, employment_type, email, annual_salary, hourly_rate "
                            + "from professor where dept_code = ? order by name")) {
                for (Department d : byCode.values()) {
                    ps.setString(1, d.getCode());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Professor p = mapProfessor(rs);
                            d.getProfessors().add(p);
                        }
                    }
                }
            }

            return new ArrayList<>(byCode.values());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch departments", e);
        }
    }

    private Professor mapProfessor(ResultSet rs) throws SQLException {
        int id = rs.getInt("professor_id");
        String name = rs.getString("name");
        String dept = rs.getString("dept_code");
        String email = rs.getString("email");
        String type = rs.getString("employment_type");
        Double annual = (Double) rs.getObject("annual_salary"); // may be null
        Double hourly = (Double) rs.getObject("hourly_rate"); // may be null

        if ("FULL_TIME".equalsIgnoreCase(type)) {
            FullTimeProfessor p = new FullTimeProfessor(id, name, dept, email);
            if (annual != null)
                p.setAnnualSalary(annual);
            return p;
        } else if ("PART_TIME".equalsIgnoreCase(type)) {
            PartTimeProfessor p = new PartTimeProfessor(id, name, dept, email);
            if (hourly != null)
                p.setHourlyRate(hourly);
            return p;
        } else {
            throw new IllegalArgumentException("Unknown employment_type: " + type);
        }
    }

    private void initDatabase() {
        // Run your SQL script (placed on classpath as /db-init.sql)
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                // H2 PG-mode folds unquoted identifiers to lowercase; your script sets schema:
                runSqlScript(st, "sql/db-init.sql");
            }
            conn.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    private void runSqlScript(Statement st, String classpathResource) throws Exception {
        // classpathResource should be like "sql/db-init.sql" (no leading slash)
        InputStream in = null;

        // 1) Preferred: context classloader (works well in tests and IDEs)
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl != null) {
            in = cl.getResourceAsStream(classpathResource);
        }

        // 2) Fallback: relative to this class, but from classpath root (add leading
        // slash)
        if (in == null) {
            in = LegacyRepository.class.getResourceAsStream("/" + classpathResource);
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
