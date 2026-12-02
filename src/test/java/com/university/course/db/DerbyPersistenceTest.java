package com.university.course.db;

import com.university.course.dao.PersistenceException;
import com.university.course.service.CourseCatalogService;
import com.university.course.service.EnrollmentService;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class DerbyPersistenceTest {
    @Rule
    public TemporaryFolder directory = new TemporaryFolder();

    @Test
    public void reenablingTheDatabaseRestoresEnrollmentsAndGradesWithoutReseeding() {
        String url = databaseUrl();
        try (var database = new DatabaseManager(url)) {
            var service = new EnrollmentService(database);
            service.processEnrollment("S001", "CS101");
            service.recordGrade("T001", "CS101", "S001", 88);
            new CourseCatalogService(database).deleteCourse("A001", "CS105");
        }
        try (var reopened = new DatabaseManager(url)) {
            var entry = new EnrollmentService(reopened).getTimetable("S001").get(0);
            assertEquals("CS101", entry.course().code());
            assertEquals(Integer.valueOf(88), entry.grade());
            assertTrue(reopened.read(dao -> dao.courses().findByCode("CS105")).isEmpty());
        }
    }

    @Test
    public void foreignKeyFailureRollsBackEarlierWritesInTheTransaction() {
        try (var database = new DatabaseManager(databaseUrl())) {
            assertThrows(PersistenceException.class, () -> database.write(dao -> {
                dao.enrollments().insert("S001", "CS101");
                dao.enrollments().insert("S001", "UNKNOWN");
                return null;
            }));
            assertTrue(database.read(dao -> dao.enrollments().findByStudent("S001")).isEmpty());
            int reserved = database.read(dao -> dao.enrollments().countByCourse("CS101"));
            assertEquals(0, reserved);
        }
    }

    private String databaseUrl() {
        return "jdbc:derby:" + directory.getRoot().toPath().resolve("courseDB").toAbsolutePath();
    }
}
