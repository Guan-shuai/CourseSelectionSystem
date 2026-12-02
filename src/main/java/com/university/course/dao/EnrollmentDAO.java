package com.university.course.dao;

import com.university.course.model.Enrollment;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface EnrollmentDAO {
    List<Enrollment> findByStudent(String studentId);
    List<Enrollment> findByCourse(String courseCode);
    Optional<Enrollment> find(String studentId, String courseCode);
    int countByCourse(String courseCode);
    Map<String, Integer> countByCourse();
    void insert(String studentId, String courseCode);
    void delete(String studentId, String courseCode);
    void updateGrade(String studentId, String courseCode, int grade);
}
