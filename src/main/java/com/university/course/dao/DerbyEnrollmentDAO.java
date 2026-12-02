package com.university.course.dao;

import com.university.course.model.Enrollment;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class DerbyEnrollmentDAO extends JdbcDAO implements EnrollmentDAO {
    private static final String SELECT = "SELECT STUDENT_ID, COURSE_CODE, GRADE FROM ENROLLMENTS";

    DerbyEnrollmentDAO(Connection connection) {
        super(connection);
    }

    @Override
    public List<Enrollment> findByStudent(String studentId) {
        return query(SELECT + " WHERE STUDENT_ID = ? ORDER BY COURSE_CODE", DerbyEnrollmentDAO::toEnrollment, studentId);
    }

    @Override
    public List<Enrollment> findByCourse(String courseCode) {
        return query(SELECT + " WHERE COURSE_CODE = ? ORDER BY STUDENT_ID", DerbyEnrollmentDAO::toEnrollment, courseCode);
    }

    @Override
    public Optional<Enrollment> find(String studentId, String courseCode) {
        return query(SELECT + " WHERE STUDENT_ID = ? AND COURSE_CODE = ?", DerbyEnrollmentDAO::toEnrollment,
                studentId, courseCode).stream().findFirst();
    }

    @Override
    public int countByCourse(String courseCode) {
        return query("SELECT COUNT(*) FROM ENROLLMENTS WHERE COURSE_CODE = ?", row -> row.getInt(1), courseCode).get(0);
    }

    @Override
    public Map<String, Integer> countByCourse() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (var entry : query("SELECT COURSE_CODE, COUNT(*) FROM ENROLLMENTS GROUP BY COURSE_CODE",
                row -> Map.entry(row.getString(1), row.getInt(2)))) {
            counts.put(entry.getKey(), entry.getValue());
        }
        return counts;
    }

    @Override
    public void insert(String studentId, String courseCode) {
        execute("INSERT INTO ENROLLMENTS (STUDENT_ID, COURSE_CODE) VALUES (?, ?)", studentId, courseCode);
    }

    @Override
    public void delete(String studentId, String courseCode) {
        execute("DELETE FROM ENROLLMENTS WHERE STUDENT_ID = ? AND COURSE_CODE = ?", studentId, courseCode);
    }

    @Override
    public void updateGrade(String studentId, String courseCode, int grade) {
        execute("UPDATE ENROLLMENTS SET GRADE = ? WHERE STUDENT_ID = ? AND COURSE_CODE = ?", grade, studentId, courseCode);
    }

    private static Enrollment toEnrollment(ResultSet row) throws SQLException {
        return new Enrollment(row.getString("STUDENT_ID"), row.getString("COURSE_CODE"),
                row.getObject("GRADE", Integer.class));
    }
}
