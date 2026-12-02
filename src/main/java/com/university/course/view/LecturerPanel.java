package com.university.course.view;

import com.university.course.model.Account;
import com.university.course.service.CourseCatalogService;
import com.university.course.service.EnrollmentService;
import com.university.course.service.EnrollmentService.RosterEntry;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import java.awt.BorderLayout;

final class LecturerPanel extends WorkspacePanel {
    private record CourseChoice(String code, String title) {
        @Override
        public String toString() {
            return code + " — " + title;
        }
    }

    private final Account account;
    private final EnrollmentService enrollments;
    private final JComboBox<CourseChoice> courses = new JComboBox<>();
    private final JButton grade = Theme.button("Record grade", true);
    private final DataTable<RosterEntry> roster = new DataTable<>(
            new String[]{"Student ID", "Student", "Grade"}, new int[]{130, 310, 150},
            row -> new Object[]{row.student().id(), row.student().name(), row.grade() == null ? "Pending" : row.grade()});

    LecturerPanel(Account account, CourseCatalogService catalog, EnrollmentService enrollments) {
        super("Course rosters", "View enrolled students and record grades for your assigned courses.");
        this.account = account;
        this.enrollments = enrollments;
        grade.setEnabled(false);
        roster.getSelectionModel().addListSelectionListener(event -> grade.setEnabled(roster.selected() != null));

        var courseLabel = new JLabel("Assigned course");
        courseLabel.setLabelFor(courses);
        var refresh = Theme.button("Refresh", false);
        add(section(toolbar(courseLabel, courses, grade, refresh), roster.scrollPane()), BorderLayout.CENTER);
        perform(() -> {
            for (var row : catalog.coursesForLecturer(account.id())) {
                courses.addItem(new CourseChoice(row.course().code(), row.course().title()));
            }
            reload();
        });
        courses.addActionListener(event -> perform(this::reload));
        refresh.addActionListener(event -> perform(this::reload));
        grade.addActionListener(event -> perform(this::recordGrade));
    }

    private void reload() {
        CourseChoice course = (CourseChoice) courses.getSelectedItem();
        if (course == null) {
            roster.replace(java.util.List.of());
            message("No courses are assigned to this lecturer.");
            return;
        }
        var rows = enrollments.getRoster(account.id(), course.code());
        roster.replace(rows);
        message(rows.isEmpty() ? "No students have enrolled in " + course.code() + "." : rows.size() + " enrolled.");
    }

    private void recordGrade() {
        CourseChoice course = (CourseChoice) courses.getSelectedItem();
        RosterEntry selected = roster.selected();
        if (course == null || selected == null) {
            return;
        }
        String input = selected.grade() == null ? "" : selected.grade().toString();
        while (true) {
            Object result = JOptionPane.showInputDialog(this,
                    "Enter a whole-number grade from 0 to 100 for " + selected.student().name() + ".",
                    "Grade for " + course.code(), JOptionPane.PLAIN_MESSAGE, null, null, input);
            if (result == null) {
                return;
            }
            input = result.toString().strip();
            if (input.matches("(?:[0-9]{1,2}|100)")) {
                break;
            }
            JOptionPane.showMessageDialog(this, "Enter a whole number from 0 to 100.", "Invalid grade",
                    JOptionPane.WARNING_MESSAGE);
        }
        enrollments.recordGrade(account.id(), course.code(), selected.student().id(), Integer.parseInt(input));
        reload();
        success("Grade saved for " + selected.student().name() + ".");
    }
}
