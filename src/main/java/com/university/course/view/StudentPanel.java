package com.university.course.view;

import com.university.course.model.Account;
import com.university.course.service.CourseCatalogService;
import com.university.course.service.CourseCatalogService.CourseOverview;
import com.university.course.service.EnrollmentService;
import com.university.course.service.EnrollmentService.TimetableEntry;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;

final class StudentPanel extends WorkspacePanel {
    private final Account account;
    private final CourseCatalogService catalog;
    private final EnrollmentService enrollments;
    private final DataTable<CourseOverview> available = new DataTable<>(
            new String[]{"Code", "Course", "Meeting time", "Lecturer", "Prerequisite", "Open seats"},
            new int[]{75, 220, 145, 120, 105, 85},
            row -> new Object[]{row.course().code(), row.course().title(), row.course().meeting(),
                    row.lecturer(), row.course().prerequisite() == null ? "—" : row.course().prerequisite(),
                    row.seatsLeft() + " / " + row.course().capacity()});
    private final DataTable<TimetableEntry> timetable = new DataTable<>(
            new String[]{"Code", "Course", "Meeting time", "Grade"}, new int[]{85, 300, 200, 95},
            row -> new Object[]{row.course().code(), row.course().title(), row.course().meeting(),
                    row.grade() == null ? "Pending" : row.grade()});
    private final JButton enroll = Theme.button("Enroll in selected course", true);
    private final JButton withdraw = Theme.button("Withdraw from selected course", false);
    private final JTabbedPane tabs = new JTabbedPane();

    StudentPanel(Account account, CourseCatalogService catalog, EnrollmentService enrollments) {
        super("Student enrollment", "Browse available courses and manage your timetable.");
        this.account = account;
        this.catalog = catalog;
        this.enrollments = enrollments;
        enroll.setEnabled(false);
        withdraw.setEnabled(false);
        available.getSelectionModel().addListSelectionListener(event -> enroll.setEnabled(available.selected() != null));
        timetable.getSelectionModel().addListSelectionListener(event -> {
            TimetableEntry selected = timetable.selected();
            withdraw.setEnabled(selected != null && selected.grade() == null);
        });

        var search = new JTextField(15);
        var searchLabel = new JLabel("Search courses");
        searchLabel.setLabelFor(search);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { apply(); }
            @Override
            public void removeUpdate(DocumentEvent event) { apply(); }
            @Override
            public void changedUpdate(DocumentEvent event) { apply(); }
            private void apply() { available.search(search.getText()); }
        });
        var refresh = Theme.button("Refresh", false);
        refresh.addActionListener(event -> perform(() -> {
            reload();
            message("Course lists refreshed.");
        }));
        enroll.addActionListener(event -> perform(this::enroll));
        withdraw.addActionListener(event -> perform(this::withdraw));

        tabs.addTab("Course catalog", section(toolbar(searchLabel, search, enroll, refresh), available.scrollPane()));
        tabs.addTab("My timetable", section(toolbar(withdraw, new JLabel("Graded courses are locked.")), timetable.scrollPane()));
        add(tabs, BorderLayout.CENTER);
        perform(() -> {
            reload();
            message("Select a course to enroll.");
        });
    }

    private void enroll() {
        CourseOverview row = available.selected();
        if (row == null) {
            return;
        }
        enrollments.processEnrollment(account.id(), row.course().code());
        reload();
        tabs.setSelectedIndex(1);
        success("Enrolled in " + row.course().code() + ". Your timetable has been updated.");
    }

    private void withdraw() {
        TimetableEntry row = timetable.selected();
        if (row == null || !confirm("Withdraw from " + row.course().code() + " — " + row.course().title() + "?",
                "Confirm withdrawal")) {
            return;
        }
        enrollments.processWithdrawal(account.id(), row.course().code());
        reload();
        success("Withdrew from " + row.course().code() + ".");
    }

    private void reload() {
        available.replace(catalog.browseCourses());
        timetable.replace(enrollments.getTimetable(account.id()));
    }
}
