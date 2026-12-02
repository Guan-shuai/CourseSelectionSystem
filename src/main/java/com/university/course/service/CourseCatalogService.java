package com.university.course.service;

import com.university.course.dao.CourseDAO;
import com.university.course.dao.DaoFactory;
import com.university.course.dao.UnitOfWork;
import com.university.course.model.Course;
import com.university.course.model.Meeting;
import com.university.course.model.Role;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class CourseCatalogService {
    public record CourseOverview(Course course, int enrolled, String lecturer) {
        public int seatsLeft() {
            return course.capacity() - enrolled;
        }
    }

    private final UnitOfWork database;

    public CourseCatalogService(UnitOfWork database) {
        this.database = database;
    }

    public List<CourseOverview> browseCourses() {
        return database.read(dao -> overviews(dao, dao.courses().findAll()));
    }

    public List<CourseOverview> coursesForLecturer(String lecturerId) {
        return database.read(dao -> {
            AccountService.requireRole(dao.accounts(), lecturerId, Role.LECTURER);
            return overviews(dao, dao.courses().findByLecturer(lecturerId));
        });
    }

    private static List<CourseOverview> overviews(DaoFactory dao, List<Course> courses) {
        var counts = dao.enrollments().countByCourse();
        var lecturers = new java.util.HashMap<String, String>();
        dao.accounts().findByRole(Role.LECTURER).forEach(account -> lecturers.put(account.id(), account.name()));
        return courses.stream().map(course -> new CourseOverview(course, counts.getOrDefault(course.code(), 0),
                lecturers.get(course.lecturerId()))).toList();
    }

    public void addCourse(String admin, Course input) {
        Course course = normalize(input);
        database.write(dao -> {
            AccountService.requireRole(dao.accounts(), admin, Role.ADMIN);
            if (dao.courses().findByCode(course.code()).isPresent()) {
                throw new RuleViolation("That course code already exists.");
            }
            validateReferences(dao, course);
            dao.courses().insert(course);
            return null;
        });
    }

    public void updateCourse(String admin, Course input) {
        Course course = normalize(input);
        database.write(dao -> {
            AccountService.requireRole(dao.accounts(), admin, Role.ADMIN);
            Course existing = requireCourse(dao.courses(), course.code());
            int enrolled = dao.enrollments().countByCourse(course.code());
            if (course.capacity() < enrolled) {
                throw new RuleViolation("Capacity must accommodate all " + enrolled + " enrolled students.");
            }
            if (enrolled > 0 && (!existing.meeting().equals(course.meeting())
                    || !Objects.equals(existing.prerequisite(), course.prerequisite()))) {
                throw new RuleViolation("Meeting time and prerequisite can only change when the course has no enrollments.");
            }
            validateReferences(dao, course);
            dao.courses().update(course);
            return null;
        });
    }

    public void deleteCourse(String admin, String courseCode) {
        String code = normalizeCode(courseCode);
        database.write(dao -> {
            AccountService.requireRole(dao.accounts(), admin, Role.ADMIN);
            requireCourse(dao.courses(), code);
            if (dao.enrollments().countByCourse(code) > 0) {
                throw new RuleViolation("This course still has enrollments.");
            }
            List<Course> dependent = dao.courses().findDependingOn(code);
            if (!dependent.isEmpty()) {
                throw new RuleViolation(code + " is a prerequisite for " + dependent.get(0).code() + ".");
            }
            dao.courses().delete(code);
            return null;
        });
    }

    static Course requireCourse(CourseDAO courses, String code) {
        return courses.findByCode(code).orElseThrow(() -> new RuleViolation("Course " + code + " was not found."));
    }

    private static void validateReferences(DaoFactory dao, Course course) {
        AccountService.requireRole(dao.accounts(), course.lecturerId(), Role.LECTURER);
        Set<String> visited = new HashSet<>();
        visited.add(course.code());
        String current = course.prerequisite();
        while (current != null) {
            if (!visited.add(current)) {
                throw new RuleViolation("The prerequisite would create a cycle.");
            }
            current = requireCourse(dao.courses(), current).prerequisite();
        }
    }

    private static Course normalize(Course course) {
        String code = normalizeCode(course.code());
        String title = course.title() == null ? "" : course.title().strip();
        if (title.isEmpty() || title.length() > 100) {
            throw new RuleViolation("Enter a course title between 1 and 100 characters.");
        }
        if (course.capacity() < 1) {
            throw new RuleViolation("Course capacity must be at least 1.");
        }
        validateMeeting(course.meeting());
        String prerequisite = course.prerequisite();
        if (prerequisite != null && !prerequisite.isBlank()) {
            prerequisite = normalizeCode(prerequisite);
        } else {
            prerequisite = null;
        }
        return new Course(code, title, course.capacity(), prerequisite, course.lecturerId(), course.meeting());
    }

    private static void validateMeeting(Meeting meeting) {
        if (meeting == null || meeting.day() == null || !wholeMinute(meeting.start()) || !wholeMinute(meeting.end())
                || !meeting.start().isBefore(meeting.end())) {
            throw new RuleViolation("Choose a day and enter an end time later than the start time (HH:mm).");
        }
    }

    private static boolean wholeMinute(LocalTime time) {
        return time != null && time.getSecond() == 0 && time.getNano() == 0;
    }

    static String normalizeCode(String value) {
        String code = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9][A-Z0-9-]{0,11}")) {
            throw new RuleViolation("Course codes must have 1–12 letters, digits or hyphens and start with a letter or digit.");
        }
        return code;
    }
}
