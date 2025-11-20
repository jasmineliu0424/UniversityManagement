package org.management.legacy.professor;

public class FullTimeProfessor extends Professor {
    private double annualSalary;

    public FullTimeProfessor(int id, String name, String deptCode, String email) {
        super(id, name, deptCode, email);
    }

    @Override
    public String getEmploymentType() {
        return EmploymentType.FULL_TIME.toString();
    }

    public double getAnnualSalary() {
        return annualSalary;
    }

    public void setAnnualSalary(double annualSalary) {
        this.annualSalary = annualSalary;
    }
}
