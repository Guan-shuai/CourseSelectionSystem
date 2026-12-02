package com.university.course.view;

import com.university.course.model.Account;
import com.university.course.model.Course;
import com.university.course.model.Meeting;
import com.university.course.model.Role;
import com.university.course.service.AccountService;
import com.university.course.service.CourseCatalogService;
import com.university.course.service.CourseCatalogService.CourseOverview;
import com.university.course.service.RuleViolation;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;

final class AdminPanel extends WorkspacePanel {
    private static final String NO_PREREQUISITE = "None";
    private final Account account;
    private final AccountService accounts;
    private final CourseCatalogService catalog;
    private final DataTable<CourseOverview> courses = new DataTable<>(
            new String[]{"Code", "Course", "Meeting time", "Lecturer", "Prerequisite", "Enrollment"},
            new int[]{80, 215, 140, 110, 105, 90},
            row -> new Object[]{row.course().code(), row.course().title(), row.course().meeting(),
                    row.lecturer(), row.course().prerequisite() == null ? "—" : row.course().prerequisite(),
                    row.enrolled() + " / " + row.course().capacity()});

    AdminPanel(Account account, AccountService accounts, CourseCatalogService catalog) {
        super("Course administration", "Manage the catalog, teaching assignments, and class schedules.");
        this.account = account;
        this.accounts = accounts;
        this.catalog = catalog;

        var addCourse = Theme.button("Add course", true);
        var editCourse = Theme.button("Edit selected", false);
        var deleteCourse = Theme.button("Delete selected", false);
        var refresh = Theme.button("Refresh", false);
        editCourse.setEnabled(false);
        deleteCourse.setEnabled(false);
        courses.getSelectionModel().addListSelectionListener(event -> {
            boolean selected = courses.selected() != null;
            editCourse.setEnabled(selected);
            deleteCourse.setEnabled(selected);
        });
        addCourse.addActionListener(event -> perform(() -> edit(null)));
        editCourse.addActionListener(event -> perform(() -> {
            CourseOverview row = courses.selected();
            if (row != null) {
                edit(row.course());
            }
        }));
        deleteCourse.addActionListener(event -> perform(this::delete));
        refresh.addActionListener(event -> perform(this::reload));
        add(section(toolbar(addCourse, editCourse, deleteCourse, refresh), courses.scrollPane()), BorderLayout.CENTER);
        perform(this::reload);
    }

    private void reload() {
        var rows = catalog.browseCourses();
        courses.replace(rows);
        message(rows.size() + (rows.size() == 1 ? " course" : " courses") + " in the catalog.");
    }

    private void delete() {
        CourseOverview row = courses.selected();
        if (row == null || !confirm("Delete " + row.course().code() + " — " + row.course().title() + "?",
                "Confirm course deletion")) {
            return;
        }
        catalog.deleteCourse(account.id(), row.course().code());
        reload();
        success("Deleted " + row.course().code() + ".");
    }

    private void edit(Course existing) {
        var code = new JTextField(existing == null ? "" : existing.code(), 18);
        code.setEditable(existing == null);
        var title = new JTextField(existing == null ? "" : existing.title(), 18);
        var capacity = new JTextField(existing == null ? "30" : Integer.toString(existing.capacity()), 18);
        var lecturer = new JComboBox<>(accounts.listAccounts(Role.LECTURER).toArray(Account[]::new));
        var prerequisite = new JComboBox<String>();
        prerequisite.addItem(NO_PREREQUISITE);
        for (CourseOverview row : catalog.browseCourses()) {
            if (existing == null || !row.course().code().equals(existing.code())) {
                prerequisite.addItem(row.course().code());
            }
        }
        var day = new JComboBox<>(DayOfWeek.values());
        var start = new JTextField(existing == null ? "09:00" : existing.meeting().start().toString(), 18);
        var end = new JTextField(existing == null ? "09:50" : existing.meeting().end().toString(), 18);
        if (existing != null) {
            prerequisite.setSelectedItem(Objects.requireNonNullElse(existing.prerequisite(), NO_PREREQUISITE));
            day.setSelectedItem(existing.meeting().day());
            for (int i = 0; i < lecturer.getItemCount(); i++) {
                if (lecturer.getItemAt(i).id().equals(existing.lecturerId())) {
                    lecturer.setSelectedIndex(i);
                    break;
                }
            }
        }

        var form = Theme.panel(new GridLayout(0, 2, 8, 6), Theme.PAGE);
        formRow(form, "Course code", code);
        formRow(form, "Course title", title);
        formRow(form, "Capacity", capacity);
        formRow(form, "Lecturer", lecturer);
        formRow(form, "Prerequisite", prerequisite);
        formRow(form, "Meeting day", day);
        formRow(form, "Start time (HH:mm)", start);
        formRow(form, "End time (HH:mm)", end);

        String heading = existing == null ? "Add course" : "Edit " + existing.code();
        while (JOptionPane.showConfirmDialog(this, form, heading, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Account assigned = (Account) lecturer.getSelectedItem();
                String required = (String) prerequisite.getSelectedItem();
                var meeting = new Meeting((DayOfWeek) day.getSelectedItem(), parseTime(start.getText()),
                        parseTime(end.getText()));
                var course = new Course(code.getText(), title.getText(), parseCapacity(capacity.getText()),
                        NO_PREREQUISITE.equals(required) ? null : required, assigned == null ? null : assigned.id(), meeting);
                if (existing == null) {
                    catalog.addCourse(account.id(), course);
                } else {
                    catalog.updateCourse(account.id(), course);
                }
                reload();
                success("Saved " + course.code().strip().toUpperCase(java.util.Locale.ROOT) + ".");
                return;
            } catch (RuleViolation violation) {
                JOptionPane.showMessageDialog(this, violation.getMessage(), "Check course details",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private static int parseCapacity(String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException exception) {
            throw new RuleViolation("Enter a whole number for capacity.");
        }
    }

    private static LocalTime parseTime(String value) {
        String text = value.strip();
        try {
            if (text.matches("[0-9]{2}:[0-9]{2}")) {
                return LocalTime.parse(text);
            }
        } catch (DateTimeParseException ignored) {
            // The form displays a single message for both format and range errors.
        }
        throw new RuleViolation("Enter a valid time in HH:mm format, such as 09:30.");
    }

    private static void formRow(javax.swing.JPanel form, String text, JComponent field) {
        var label = new JLabel(text);
        label.setLabelFor(field);
        form.add(label);
        form.add(field);
    }
}
