package com.university.course.service;

import com.university.course.db.DatabaseManager;
import com.university.course.model.Course;
import com.university.course.model.Meeting;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class CourseWorkflowTest {
    private String url;
    private DatabaseManager database;
    private EnrollmentService enrollment;
    private CourseCatalogService catalog;

    @Before
    public void createDatabase() {
        url = "jdbc:derby:memory:course_" + UUID.randomUUID();
        database = new DatabaseManager(url);
        enrollment = new EnrollmentService(database);
        catalog = new CourseCatalogService(database);
    }

    @After
    public void dropDatabase() throws SQLException {
        try {
            DriverManager.getConnection(url + ";drop=true").close();
        } catch (SQLException exception) {
            if (!"08006".equals(exception.getSQLState())) {
                throw exception;
            }
        }
    }

    @Test
    public void enrollmentAndWithdrawalUpdateTimetableAndSeatCount() {
        enrollment.processEnrollment("S001", " cs101 ");
        assertEquals(List.of("CS101"), enrolledCourses("S001"));
        assertEquals(29, overview("CS101").seatsLeft());
        enrollment.processWithdrawal("S001", "CS101");
        assertTrue(enrolledCourses("S001").isEmpty());
        assertEquals(30, overview("CS101").seatsLeft());
    }

    @Test
    public void prerequisiteIsRequiredBeforeEnrollment() {
        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> enrollment.processEnrollment("S001", "CS102"));
        assertTrue(violation.getMessage().contains("CS101"));
        assertTrue(enrolledCourses("S001").isEmpty());
        enrollment.processEnrollment("S001", "CS101");
        enrollment.processEnrollment("S001", "CS102");
        assertEquals(List.of("CS101", "CS102"), enrolledCourses("S001"));
    }

    @Test
    public void duplicateEnrollmentDoesNotConsumeAnotherSeat() {
        enrollment.processEnrollment("S001", "CS101");
        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> enrollment.processEnrollment("S001", "CS101"));
        assertTrue(violation.getMessage().contains("already enrolled"));
        assertEquals(29, overview("CS101").seatsLeft());
    }

    @Test
    public void fullCourseRejectsAnotherStudentAndOpensOnWithdrawal() {
        enrollment.processEnrollment("S001", "CS105");
        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> enrollment.processEnrollment("S002", "CS105"));
        assertTrue(violation.getMessage().contains("full"));
        assertEquals(0, overview("CS105").seatsLeft());
        enrollment.processWithdrawal("S001", "CS105");
        enrollment.processEnrollment("S002", "CS105");
        assertEquals(List.of("CS105"), enrolledCourses("S002"));
    }

    @Test
    public void onlyOneStudentCanTakeTheLastSeat() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var first = executor.submit(reserveLab(start, "S001"));
            var second = executor.submit(reserveLab(start, "S002"));
            start.countDown();
            assertNotEquals(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertEquals(1, overview("CS105").enrolled());
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    public void timetableReadsCanOverlapRepeatedEnrollmentChanges() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var reader = executor.submit(() -> {
                assertTrue(start.await(5, TimeUnit.SECONDS));
                for (int i = 0; i < 12; i++) {
                    List<String> timetable = enrolledCourses("S001");
                    assertTrue(timetable.isEmpty() || timetable.equals(List.of("CS101")));
                }
                return null;
            });
            var writer = executor.submit(() -> {
                assertTrue(start.await(5, TimeUnit.SECONDS));
                for (int i = 0; i < 6; i++) {
                    enrollment.processEnrollment("S001", "CS101");
                    enrollment.processWithdrawal("S001", "CS101");
                }
                return null;
            });
            start.countDown();
            reader.get(15, TimeUnit.SECONDS);
            writer.get(15, TimeUnit.SECONDS);
            assertEquals(30, overview("CS101").seatsLeft());
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    public void timetableRejectsOverlappingMeetingsAndAllowsAdjacentOnes() {
        enrollment.processEnrollment("S001", "CS101");
        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> enrollment.processEnrollment("S001", "CS103"));
        assertTrue(violation.getMessage().contains("overlaps"));
        catalog.addCourse("A001", new Course("CS106", "Algorithms", 5, null, "T001",
                new Meeting(DayOfWeek.MONDAY, LocalTime.of(9, 50), LocalTime.of(10, 20))));
        enrollment.processEnrollment("S001", "CS106");
        assertEquals(List.of("CS101", "CS106"), enrolledCourses("S001"));
    }

    @Test
    public void withdrawalOfMissingEnrollmentDoesNotChangeSeats() {
        assertThrows(RuleViolation.class, () -> enrollment.processWithdrawal("S001", "CS101"));
        assertEquals(30, overview("CS101").seatsLeft());
    }

    @Test
    public void onlyAssignedLecturerCanSaveGradeAndGradedEnrollmentIsLocked() {
        enrollment.processEnrollment("S001", "CS101");
        assertThrows(RuleViolation.class, () -> enrollment.recordGrade("T002", "CS101", "S001", 80));
        assertThrows(RuleViolation.class, () -> enrollment.recordGrade("T001", "CS101", "S001", 101));
        assertNull(enrollment.getRoster("T001", "CS101").get(0).grade());
        enrollment.recordGrade("T001", "CS101", "S001", 100);
        assertEquals(Integer.valueOf(100), enrollment.getTimetable("S001").get(0).grade());
        assertThrows(RuleViolation.class, () -> enrollment.processWithdrawal("S001", "CS101"));
        assertEquals(29, overview("CS101").seatsLeft());
    }

    @Test
    public void administratorCanCreateUpdateAndDeleteCourse() {
        Course original = overview("CS104").course();
        Course course = new Course("C200", "Practice", 2, "CS104", "T002", original.meeting());
        catalog.addCourse("A001", course);
        assertEquals(course, overview("C200").course());
        Course updated = new Course("C200", "Applied Practice", 10, null, "T002", original.meeting());
        catalog.updateCourse("A001", updated);
        assertEquals(updated, overview("C200").course());
        catalog.deleteCourse("A001", "C200");
        assertFalse(catalog.browseCourses().stream().anyMatch(row -> row.course().code().equals("C200")));
    }

    @Test
    public void administratorCannotIntroducePrerequisiteCycleOrDeleteRequiredCourse() {
        Course existing = overview("CS101").course();
        Course cycle = new Course(existing.code(), existing.title(), existing.capacity(), "CS102",
                existing.lecturerId(), existing.meeting());
        assertThrows(RuleViolation.class, () -> catalog.updateCourse("A001", cycle));
        assertThrows(RuleViolation.class, () -> catalog.deleteCourse("A001", "CS101"));
        assertEquals(existing, overview("CS101").course());
    }

    @Test
    public void enrolledCourseRejectsDeletionAndCapacityBelowRosterSize() {
        enrollment.processEnrollment("S001", "CS104");
        enrollment.processEnrollment("S002", "CS104");
        Course existing = overview("CS104").course();
        Course smaller = new Course(existing.code(), existing.title(), 1, existing.prerequisite(),
                existing.lecturerId(), existing.meeting());
        assertThrows(RuleViolation.class, () -> catalog.updateCourse("A001", smaller));
        assertThrows(RuleViolation.class, () -> catalog.deleteCourse("A001", "CS104"));
        assertEquals(existing, overview("CS104").course());
        assertEquals(2, overview("CS104").enrolled());
    }

    @Test
    public void rolesAreCheckedByServicesForMutations() {
        assertThrows(RuleViolation.class, () -> enrollment.processEnrollment("T001", "CS105"));
        assertThrows(RuleViolation.class, () -> catalog.deleteCourse("S001", "CS105"));
        assertEquals(1, overview("CS105").seatsLeft());
    }

    private Callable<Boolean> reserveLab(CountDownLatch start, String studentId) {
        return () -> {
            assertTrue(start.await(5, TimeUnit.SECONDS));
            try {
                enrollment.processEnrollment(studentId, "CS105");
                return true;
            } catch (RuleViolation violation) {
                assertTrue(violation.getMessage(), violation.getMessage().contains("full"));
                return false;
            }
        };
    }

    private List<String> enrolledCourses(String studentId) {
        return enrollment.getTimetable(studentId).stream().map(row -> row.course().code()).toList();
    }

    private CourseCatalogService.CourseOverview overview(String code) {
        return catalog.browseCourses().stream().filter(row -> row.course().code().equals(code))
                .findFirst().orElseThrow();
    }
}
