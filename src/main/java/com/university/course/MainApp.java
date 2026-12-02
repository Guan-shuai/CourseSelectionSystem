package com.university.course;

import com.university.course.model.Student;
import com.university.course.repository.FileRepository;
import com.university.course.service.EnrollmentService;
import java.nio.file.Path;
import java.util.Scanner;

public final class MainApp {
    private MainApp() {
    }

    public static void main(String[] args) {
        Student student = new Student("S001", "Alice");
        EnrollmentService service = new EnrollmentService(new FileRepository(Path.of("data")));
        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                System.out.println("""
                        === Course Selection System ===
                        1. Browse Courses
                        2. Enroll in a Course
                        3. Withdraw from a Course
                        4. View My Timetable
                        5. Exit""");
                if (!input.hasNextLine()) {
                    return;
                }
                String choice = input.nextLine().strip();
                try {
                    switch (choice) {
                        case "1" -> service.browseCourses().forEach(System.out::println);
                        case "2", "3" -> {
                            System.out.print("Course code: ");
                            if (!input.hasNextLine()) {
                                return;
                            }
                            String code = input.nextLine();
                            if (choice.equals("2")) {
                                service.processEnrollment(student.id(), code);
                                System.out.println("Enrollment saved.");
                            } else {
                                service.processWithdrawal(student.id(), code);
                                System.out.println("Withdrawal saved.");
                            }
                        }
                        case "4" -> service.getTimetable(student.id()).forEach(System.out::println);
                        case "5" -> { return; }
                        default -> System.out.println("Invalid input!");
                    }
                } catch (IllegalArgumentException exception) {
                    System.out.println(exception.getMessage());
                }
            }
        }
    }
}
