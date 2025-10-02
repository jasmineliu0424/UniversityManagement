package org.management;

import org.management.college.Department;
import org.management.payroll.PaymentProcessor;
import org.management.persistency.LegacyRepository;
import org.management.shipping.ShippingService;

public class Main {
    public static void main(String[] args) {
        LegacyRepository repo = new LegacyRepository();

        // Fetch departments with their students & professors
        var departments = repo.fetchDepartmentsWithStudentsAndProfessors();

        // Print a quick summary

        System.out.println("\nUniversity Payroll Summary");
        for (Department d : departments) {
            System.out.println(d.getCode() + " - " + d.getName());
            System.out.println("  Students:");
            d.getStudents().forEach(s -> System.out.println("    • " + s.name() + " (" + s.address() + ")"));
            System.out.println("  Professors:");
            d.getProfessors().forEach(p -> System.out.println("    • [" + p.getName() + "] " +p.getEmploymentType()));

            System.out.println();
        }

        // Process payroll for all professors
        PaymentProcessor processor = new PaymentProcessor();
        System.out.println("\nProcessing Payroll...");
        for (Department department : departments) {
            processor.run(department);
            System.out.println();
        }


        // Process shipping for all students
        ShippingService service = new ShippingService();
        System.out.println("\nProcessing Shipping...");
        for (Department department : departments) {
            service.planDelivery(department);
            System.out.println();
        }

    }
}
