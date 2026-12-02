package com.university.course.db;

import com.university.course.dao.DaoFactory;
import com.university.course.model.Course;
import com.university.course.model.Meeting;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

final class Schema {
    private Schema() {
    }

    static void initialize(Connection connection) throws SQLException {
        try (var tables = connection.getMetaData().getTables(null, "APP", "APP_ACCOUNT", new String[]{"TABLE"})) {
            if (tables.next()) {
                return;
            }
        }
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE APP_ACCOUNT (
                        ACCOUNT_ID VARCHAR(12) PRIMARY KEY,
                        DISPLAY_NAME VARCHAR(80) NOT NULL,
                        USER_ROLE VARCHAR(10) NOT NULL CHECK (USER_ROLE IN ('STUDENT', 'LECTURER', 'ADMIN'))
                    )
                    """);
            sql.executeUpdate("""
                    CREATE TABLE COURSES (
                        CODE VARCHAR(12) PRIMARY KEY,
                        TITLE VARCHAR(100) NOT NULL,
                        CAPACITY INT NOT NULL CHECK (CAPACITY >= 1),
                        PREREQUISITE VARCHAR(12) REFERENCES COURSES(CODE),
                        LECTURER_ID VARCHAR(12) NOT NULL REFERENCES APP_ACCOUNT(ACCOUNT_ID),
                        MEETING_DAY INT NOT NULL CHECK (MEETING_DAY BETWEEN 1 AND 7),
                        START_MIN INT NOT NULL CHECK (START_MIN BETWEEN 0 AND 1439),
                        END_MIN INT NOT NULL CHECK (END_MIN BETWEEN 1 AND 1439),
                        CHECK (START_MIN < END_MIN),
                        CHECK (CODE <> PREREQUISITE)
                    )
                    """);
            sql.executeUpdate("""
                    CREATE TABLE ENROLLMENTS (
                        STUDENT_ID VARCHAR(12) NOT NULL REFERENCES APP_ACCOUNT(ACCOUNT_ID),
                        COURSE_CODE VARCHAR(12) NOT NULL REFERENCES COURSES(CODE),
                        GRADE INT CHECK (GRADE BETWEEN 0 AND 100),
                        PRIMARY KEY (STUDENT_ID, COURSE_CODE)
                    )
                    """);
            sql.executeUpdate("CREATE INDEX ENROLLMENTS_BY_COURSE ON ENROLLMENTS(COURSE_CODE)");
            sql.executeUpdate("""
                    INSERT INTO APP_ACCOUNT VALUES
                    ('S001', 'Alice Chen', 'STUDENT'), ('S002', 'Ben Lin', 'STUDENT'),
                    ('T001', 'Dr. Morgan', 'LECTURER'), ('T002', 'Dr. Patel', 'LECTURER'),
                    ('A001', 'Course Office', 'ADMIN')
                    """);
        }
        var courses = DaoFactory.forConnection(connection).courses();
        List.of(
                seed("CS101", "Intro to Programming", 30, null, "T001", DayOfWeek.MONDAY, 9),
                seed("CS102", "Data Structures", 25, "CS101", "T001", DayOfWeek.WEDNESDAY, 10),
                seed("CS103", "Computer Systems", 24, null, "T002", DayOfWeek.MONDAY, 9),
                seed("CS104", "Software Design", 20, null, "T002", DayOfWeek.THURSDAY, 14),
                seed("CS105", "Programming Lab", 1, null, "T001", DayOfWeek.FRIDAY, 11)
        ).forEach(courses::insert);
    }

    private static Course seed(String code, String title, int capacity, String prerequisite, String lecturer,
            DayOfWeek day, int hour) {
        return new Course(code, title, capacity, prerequisite, lecturer,
                new Meeting(day, LocalTime.of(hour, 0), LocalTime.of(hour, 50)));
    }
}
