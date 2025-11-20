package org.management.legacy.college;

import org.management.legacy.professor.Professor;
import org.management.legacy.student.Student;

import java.util.ArrayList;
import java.util.List;

public class Department {
    private final String code; // e.g., "ECE"
    private final String name; // e.g., "Electrical & Computer Engineering"
    private final List<Student> students = new ArrayList<>();
    private final List<Professor> professors = new ArrayList<>();

    public Department(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public List<Student> getStudents() {
        return students;
    }

    public List<Professor> getProfessors() {
        return professors;
    }

    @Override
    public String toString() {
        return "Department{" + "code='" + code + '\'' + ", name='" + name + '\'' + ", students=" + students.size()
                + ", professors=" + professors.size() + '}';
    }

}
