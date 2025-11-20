package org.management.legacy.professor;

public enum EmploymentType {
    FULL_TIME("Full Time"),
    PART_TIME("Part Time");

    private final String displayName;

    EmploymentType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
