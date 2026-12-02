package com.university.course.view;

import com.university.course.dao.PersistenceException;
import com.university.course.service.RuleViolation;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.logging.Level;
import java.util.logging.Logger;

abstract class WorkspacePanel extends JPanel {
    private static final Logger LOG = Logger.getLogger(WorkspacePanel.class.getName());
    private final JLabel status = Theme.label(" ", 13, Font.PLAIN, Theme.MUTED);

    WorkspacePanel(String title, String description) {
        super(new BorderLayout(0, 16));
        setBackground(Theme.PAGE);
        setBorder(Theme.padding(22, 28, 16, 28));

        var heading = Theme.panel(null, Theme.PAGE);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.label(title, 25, Font.BOLD, Theme.INK));
        heading.add(Box.createVerticalStrut(5));
        heading.add(Theme.label(description, 13, Font.PLAIN, Theme.MUTED));
        add(heading, BorderLayout.NORTH);
        add(status, BorderLayout.SOUTH);
    }

    final void perform(Runnable action) {
        status.setText(" ");
        try {
            action.run();
        } catch (RuleViolation violation) {
            error(violation.getMessage());
        } catch (PersistenceException exception) {
            LOG.log(Level.WARNING, "Course data operation failed", exception);
            error("The database operation could not be completed. Refresh and try again.");
        }
    }

    final void message(String text) {
        status.setForeground(Theme.MUTED);
        status.setText(text);
    }

    final void success(String text) {
        status.setForeground(Theme.SUCCESS);
        status.setText(text);
    }

    final void error(String text) {
        status.setForeground(Theme.ERROR);
        status.setText(text);
    }

    final boolean confirm(String text, String title) {
        return JOptionPane.showConfirmDialog(this, text, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    static JPanel toolbar(JComponent... components) {
        var bar = Theme.panel(new FlowLayout(FlowLayout.LEADING, 8, 4), Theme.PAGE);
        for (JComponent component : components) {
            bar.add(component);
        }
        return bar;
    }

    static JPanel section(JComponent tools, JComponent content) {
        var panel = Theme.panel(new BorderLayout(0, 8), Theme.PAGE);
        panel.setBorder(Theme.padding(12, 8, 8, 8));
        panel.add(tools, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }
}
