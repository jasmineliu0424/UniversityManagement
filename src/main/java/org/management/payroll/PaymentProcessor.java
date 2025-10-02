package org.management.payroll;


import org.management.college.Department;
import org.management.paycheck.FullTimePaycheck;
import org.management.paycheck.Paycheck;
import org.management.professor.Professor;

import java.util.List;

public class PaymentProcessor {

    public void run(Department department) {
        List<Professor> professors = department.getProfessors();

        System.out.println("Payroll for " + department);

        for (Professor prof : professors) {
            Paycheck paycheck = prof.createPaycheck();
            double bonus;

            if (paycheck instanceof FullTimePaycheck) {
                bonus = department.bonus * department.students.size();
            } else {
                bonus = (department.bonus / 2d) * department.students.size();
            }

            paycheck.setPayableAmount(paycheck.getPayableAmount() + bonus);
            simulatePay(paycheck);
        }
    }

    private void simulatePay(Paycheck paycheck) {
        System.out.printf("Employee %s received %.2f dollars%n",
                paycheck.getPayableTo(),
                paycheck.getPayableAmount());
    }
}
