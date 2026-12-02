package com.university.course.service;

import com.university.course.model.Course;
import com.university.course.model.Enrollment;
import com.university.course.repository.IRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EnrollmentService {
    private final IRepository repository;

    public EnrollmentService(IRepository repository) {
        this.repository = repository;
    }

    public List<Course> browseCourses() {
        return repository.courses();
    }

    public void processEnrollment(String studentId, String courseCode) {
        String code = courseCode.strip().toUpperCase(Locale.ROOT);
        Course course = browseCourses().stream().filter(c -> c.code().equals(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Course not found."));
        List<Enrollment> entries = new ArrayList<>(repository.enrollments());
        Enrollment entry = new Enrollment(studentId, code);
        if (entries.contains(entry)) {
            throw new IllegalArgumentException("Already enrolled in this course.");
        }
        if (entries.stream().filter(e -> e.courseCode().equals(code)).count() >= course.capacity()) {
            throw new IllegalArgumentException("Course is full.");
        }
        if (!course.prerequisite().isBlank() && !entries.contains(new Enrollment(studentId, course.prerequisite()))) {
            throw new IllegalArgumentException("Prerequisite " + course.prerequisite() + " is required.");
        }
        entries.add(entry);
        repository.save(entries);
    }

    public void processWithdrawal(String studentId, String courseCode) {
        List<Enrollment> entries = new ArrayList<>(repository.enrollments());
        if (!entries.remove(new Enrollment(studentId, courseCode.strip().toUpperCase(Locale.ROOT)))) {
            throw new IllegalArgumentException("You are not enrolled in this course.");
        }
        repository.save(entries);
    }

    public List<Enrollment> getTimetable(String studentId) {
        return repository.enrollments().stream().filter(e -> e.studentId().equals(studentId)).toList();
    }
}
