package org.management.college;

import org.management.professor.Professor;
import org.management.student.Student;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Department {
    private final String code; // e.g., "ECE"
    private final String name; // e.g., "Electrical & Computer Engineering"
    public final List<Student> students = new ArrayList<>();
    public final List<Professor> professors = new ArrayList<>();
    public double bonus = 100d; // Base bonus for full-time professors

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
        return "Department{" + "code='" + code + '\'' + ", name='" + name + '\'' + ", students=" + students.size() + ", professors=" + professors.size() + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Department that)) return false;
        return Objects.equals(code, that.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

}
