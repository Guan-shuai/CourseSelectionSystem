package com.university.course.dao;

import java.sql.Connection;

public record DaoFactory(CourseDAO courses, EnrollmentDAO enrollments, AccountDAO accounts) {
    public static DaoFactory forConnection(Connection connection) {
        return new DaoFactory(new DerbyCourseDAO(connection), new DerbyEnrollmentDAO(connection),
                new DerbyAccountDAO(connection));
    }
}
