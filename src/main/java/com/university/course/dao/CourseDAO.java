package com.university.course.dao;

import com.university.course.model.Course;
import java.util.List;
import java.util.Optional;

public interface CourseDAO {
    List<Course> findAll();
    Optional<Course> findByCode(String code);
    List<Course> findByLecturer(String lecturerId);
    List<Course> findDependingOn(String code);
    void insert(Course course);
    void update(Course course);
    void delete(String code);
}
