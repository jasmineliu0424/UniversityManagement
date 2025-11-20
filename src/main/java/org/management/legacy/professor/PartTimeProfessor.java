package org.management.legacy.professor;

public class PartTimeProfessor extends Professor {
    private double hourlyRate;

    public PartTimeProfessor(int id, String name, String deptCode, String email) {
        super(id, name, deptCode, email);
    }

    @Override
    public String getEmploymentType() {
        return EmploymentType.PART_TIME.toString();
    }

    public double getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(double hourlyRate) {
        this.hourlyRate = hourlyRate;
    }
}
