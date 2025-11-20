package org.management.legacy.student;

public record Student(String name, String address, String coursesRegistered, String homeDepartmentCode) {

    @Override
    public String toString() {
        return "Student{name='" + name + "', dept='" + homeDepartmentCode + "'}";
    }

}
