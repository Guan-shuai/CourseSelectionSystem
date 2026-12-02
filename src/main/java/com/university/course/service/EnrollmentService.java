package com.university.course.service;

import com.university.course.dao.DaoFactory;
import com.university.course.dao.UnitOfWork;
import com.university.course.model.Course;
import com.university.course.model.Enrollment;
import com.university.course.model.Role;
import com.university.course.model.Student;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public final class EnrollmentService {
    public record TimetableEntry(Course course, Integer grade) {
    }

    public record RosterEntry(Student student, Integer grade) {
    }

    private final UnitOfWork database;

    public EnrollmentService(UnitOfWork database) {
        this.database = database;
    }

    public void processEnrollment(String studentId, String courseCode) {
        String code = CourseCatalogService.normalizeCode(courseCode);
        database.write(dao -> {
            AccountService.requireRole(dao.accounts(), studentId, Role.STUDENT);
            Course target = CourseCatalogService.requireCourse(dao.courses(), code);
            if (dao.enrollments().find(studentId, code).isPresent()) {
                throw new RuleViolation("You are already enrolled in " + code + ".");
            }
            if (dao.enrollments().countByCourse(code) >= target.capacity()) {
                throw new RuleViolation(code + " is full.");
            }
            if (target.prerequisite() != null && dao.enrollments().find(studentId, target.prerequisite()).isEmpty()) {
                throw new RuleViolation("Enroll in prerequisite " + target.prerequisite() + " first.");
            }
            for (TimetableEntry entry : timetable(dao, studentId)) {
                if (entry.course().meeting().overlaps(target.meeting())) {
                    throw new RuleViolation(code + " overlaps with " + entry.course().code() + " on your timetable.");
                }
            }
            dao.enrollments().insert(studentId, code);
            return null;
        });
    }

    public void processWithdrawal(String studentId, String courseCode) {
        String code = CourseCatalogService.normalizeCode(courseCode);
        database.write(dao -> {
            AccountService.requireRole(dao.accounts(), studentId, Role.STUDENT);
            Enrollment entry = requireEnrollment(dao, studentId, code);
            if (entry.grade() != null) {
                throw new RuleViolation("A graded enrollment cannot be withdrawn.");
            }
            dao.enrollments().delete(studentId, code);
            return null;
        });
    }

    public List<TimetableEntry> getTimetable(String studentId) {
        return database.read(dao -> {
            AccountService.requireRole(dao.accounts(), studentId, Role.STUDENT);
            return timetable(dao, studentId);
        });
    }

    private static List<TimetableEntry> timetable(DaoFactory dao, String studentId) {
        return dao.enrollments().findByStudent(studentId).stream()
                .map(entry -> new TimetableEntry(CourseCatalogService.requireCourse(dao.courses(), entry.courseCode()),
                        entry.grade()))
                .sorted(Comparator.comparing((TimetableEntry entry) -> entry.course().meeting().day())
                        .thenComparing(entry -> entry.course().meeting().start())
                        .thenComparing(entry -> entry.course().code()))
                .toList();
    }

    public List<RosterEntry> getRoster(String lecturerId, String courseCode) {
        String code = CourseCatalogService.normalizeCode(courseCode);
        return database.read(dao -> {
            requireLecturerOfCourse(dao, lecturerId, code);
            var names = new HashMap<String, Student>();
            dao.accounts().findByRole(Role.STUDENT).forEach(account ->
                    names.put(account.id(), new Student(account.id(), account.name())));
            return dao.enrollments().findByCourse(code).stream()
                    .map(entry -> new RosterEntry(names.get(entry.studentId()), entry.grade())).toList();
        });
    }

    public void recordGrade(String lecturerId, String courseCode, String studentId, int grade) {
        if (grade < 0 || grade > 100) {
            throw new RuleViolation("Enter a whole-number grade from 0 to 100.");
        }
        String code = CourseCatalogService.normalizeCode(courseCode);
        database.write(dao -> {
            requireLecturerOfCourse(dao, lecturerId, code);
            requireEnrollment(dao, studentId, code);
            dao.enrollments().updateGrade(studentId, code, grade);
            return null;
        });
    }

    private static Enrollment requireEnrollment(DaoFactory dao, String studentId, String code) {
        return dao.enrollments().find(studentId, code)
                .orElseThrow(() -> new RuleViolation("There is no active enrollment for " + code + "."));
    }

    private static void requireLecturerOfCourse(DaoFactory dao, String lecturerId, String code) {
        AccountService.requireRole(dao.accounts(), lecturerId, Role.LECTURER);
        Course course = CourseCatalogService.requireCourse(dao.courses(), code);
        if (!Objects.equals(course.lecturerId(), lecturerId)) {
            throw new RuleViolation("Only the assigned lecturer can access this roster.");
        }
    }
}
