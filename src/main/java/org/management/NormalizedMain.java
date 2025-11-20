package org.management;

import org.management.normalized.college.NormalizedDepartment;
import org.management.persistency.NormalizedRepository;

import java.util.List;

/**
 * Main class for running the normalized domain model.
 * Demonstrates usage of the normalized repository and domain classes.
 */
public class NormalizedMain {

    public static void main(String[] args) {
        System.out.println("=== Normalized Schema Demo ===\n");

        NormalizedRepository repo = new NormalizedRepository("sql/db-init-migration.sql");

        // Fetch departments with their students & professors
        List<NormalizedDepartment> departments = repo.fetchDepartmentsWithStudentsAndProfessors();

        // Print a quick summary
        System.out.println("\nNormalized University Department Summary");
        for (NormalizedDepartment dept : departments) {
            // TODO: Print department details once implemented
            System.out.println();
        }

        System.out.println("=== Normalized Demo Complete ===");
    }
}
