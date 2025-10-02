package org.management.professor;

public class FullTimeProfessor extends Professor {
    private double annualSalary;

    public FullTimeProfessor(int id, String name, String deptCode, String email) {
        super(id, name, deptCode, email);
    }

    @Override
    public String getEmploymentType() {
        return "FULL_TIME";
    }


    public double getAnnualSalary() {
        return annualSalary;
    }

    public void setAnnualSalary(double annualSalary) {
        this.annualSalary = annualSalary;
    }
}
