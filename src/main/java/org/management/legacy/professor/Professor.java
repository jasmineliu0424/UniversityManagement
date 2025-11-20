package org.management.legacy.professor;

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

    public abstract String getEmploymentType();
}
