package com.university.course.repository;

import com.university.course.model.Course;
import com.university.course.model.Enrollment;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class FileRepository implements IRepository {
    private final Path courses;
    private final Path enrollments;

    public FileRepository(Path directory) {
        courses = directory.resolve("courses.txt");
        enrollments = directory.resolve("enrollments.txt");
        try {
            Files.createDirectories(directory);
            if (Files.notExists(courses)) {
                Files.write(courses, List.of("CS101\tIntro to Programming\t30\t",
                        "CS102\tData Structures\t25\tCS101"));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public List<Course> courses() {
        return read(courses).stream().map(line -> line.split("\t", -1))
                .map(p -> new Course(p[0], p[1], Integer.parseInt(p[2]), p[3])).toList();
    }

    @Override
    public List<Enrollment> enrollments() {
        return read(enrollments).stream().map(line -> line.split("\t"))
                .map(p -> new Enrollment(p[0], p[1])).toList();
    }

    @Override
    public void save(List<Enrollment> entries) {
        try {
            Files.write(enrollments, entries.stream()
                    .map(entry -> entry.studentId() + "\t" + entry.courseCode()).toList());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private List<String> read(Path path) {
        try {
            return Files.exists(path) ? Files.readAllLines(path) : List.of();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
