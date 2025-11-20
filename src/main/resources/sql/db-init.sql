-- Create and switch to schema (H2)
CREATE SCHEMA IF NOT EXISTS course_registration_init;

SET SCHEMA course_registration_init;

CREATE TABLE
    IF NOT EXISTS Student (
        name VARCHAR(50),
        address VARCHAR(50),
        courses_registered VARCHAR(50),
        student_home_department VARCHAR(20)
    );

INSERT INTO
    Student (
        name,
        address,
        courses_registered,
        student_home_department
    )
VALUES
    (
        'John Doe',
        'Mountain View, CA, USA',
        'FSE, SVT, Refactoring',
        'ECE'
    ),
    (
        'Eliza Doe',
        'Mountain View, CA, USA',
        'FSE, SVT, Refactoring',
        'ECE'
    ),
    (
        'John Oliver',
        'Palo Alto, CA, USA',
        'CC, ICS, Refactoring',
        'III'
    ),
    (
        'Amir Hossein',
        'Susa, Iran',
        'CC, DSSE, Refactoring',
        'III'
    ),
    (
        'Bob',
        'San Jose, CA, USA',
        'Distributed Systems, Cloud Infra, ACC',
        'INI'
    ),
    (
        'Alice',
        'Rio de Janeiro, RJ, BR',
        'AI, ML, Data Science',
        'CS'
    );

CREATE TABLE
    IF NOT EXISTS Department (
        dept_code VARCHAR(20) PRIMARY KEY, -- e.g., 'ECE', 'III', 'INI', 'CS'
        dept_name VARCHAR(100) NOT NULL
    );

INSERT INTO
    Department (dept_code, dept_name)
VALUES
    ('ECE', 'Electrical & Computer Engineering'),
    ('III', 'Integrated Innovation Institute'),
    ('INI', 'Information Networking Institute'),
    ('CS', 'Computer Science');

ALTER TABLE Student ADD CONSTRAINT fk_student_home_dept FOREIGN KEY (student_home_department) REFERENCES Department (dept_code) ON DELETE SET NULL;

CREATE TABLE
    IF NOT EXISTS Professor (
        professor_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
        name VARCHAR(100) NOT NULL,
        dept_code VARCHAR(20) NOT NULL,
        employment_type VARCHAR(20) NOT NULL CHECK (employment_type IN ('FULL_TIME', 'PART_TIME')),
        email VARCHAR(255),
        annual_salary DOUBLE,
        hourly_rate DOUBLE,
        CONSTRAINT fk_prof_dept FOREIGN KEY (dept_code) REFERENCES Department (dept_code) ON DELETE SET NULL
    );

INSERT INTO
    Professor (
        name,
        dept_code,
        employment_type,
        email,
        annual_salary
    )
VALUES
    (
        'Dr. Smith',
        'ECE',
        'FULL_TIME',
        'smith@university.edu',
        120000.00
    ),
    (
        'Prof. Kim',
        'INI',
        'FULL_TIME',
        'kim@university.edu',
        120000.00
    );

INSERT INTO
    Professor (
        name,
        dept_code,
        employment_type,
        email,
        hourly_rate
    )
VALUES
    (
        'Dr. Jane',
        'ECE',
        'PART_TIME',
        'jane@university.edu',
        80.00
    ),
    (
        'Dr. Lee',
        'CS',
        'PART_TIME',
        'lee@university.edu',
        80.00
    ),
    (
        'Prof. Rao',
        'III',
        'PART_TIME',
        'rao@university.edu',
        80.00
    );