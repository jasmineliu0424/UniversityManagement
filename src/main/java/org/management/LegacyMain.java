package org.management;

import org.management.legacy.college.Department;
import org.management.persistency.LegacyRepository;

/**
 * Main class for running the legacy domain model.
 * Demonstrates usage of the legacy repository and domain classes.
 */
public class LegacyMain {
    public static void main(String[] args) {
        System.out.println("=== Legacy System Demo ===\n");

        LegacyRepository repo = new LegacyRepository();

        // Fetch departments with their students & professors
        var departments = repo.fetchDepartmentsWithStudentsAndProfessors();

        // Print a quick summary
        System.out.println("\nUniversity Department Summary");
        for (Department d : departments) {
            System.out.println(d.getCode() + " - " + d.getName());
            System.out.println("  Students:");
            d.getStudents().forEach(s -> System.out.println("    • " + s.name() + " (" + s.address() + ")"));
            System.out.println("  Professors:");
            d.getProfessors().forEach(p -> System.out.println("    • [" + p.getName() + "] " + p.getEmploymentType()));

            System.out.println();
        }

        System.out.println("=== Legacy Demo Complete ===");
    }
}
