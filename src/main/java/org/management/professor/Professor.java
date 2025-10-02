package org.management.professor;

import org.management.paycheck.FullTimePaycheck;
import org.management.paycheck.PartTimePaycheck;
import org.management.paycheck.Paycheck;

public abstract class Professor {
    private final int id;
    private final String name;
    private final String deptCode;
    private final String email;

    public Professor(int id, String name, String deptCode, String email) {
        this.id = id;
        this.name = name;
        this.deptCode = deptCode;
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public Paycheck createPaycheck() {
        Paycheck p;

        if (this instanceof FullTimeProfessor) {
            FullTimeProfessor employee = (FullTimeProfessor) this;
            p = new FullTimePaycheck(employee.getAnnualSalary(), employee.getName());
        } else {
            PartTimeProfessor employee = (PartTimeProfessor) this;
            p = new PartTimePaycheck(employee.getHourlyRate(), this.getName());
        }

        return p;
    }

    public abstract String getEmploymentType();
}
