package com.university.course.repository;

import com.university.course.model.Course;
import com.university.course.model.Enrollment;
import java.util.List;

public interface IRepository {
    List<Course> courses();
    List<Enrollment> enrollments();
    void save(List<Enrollment> enrollments);
}
