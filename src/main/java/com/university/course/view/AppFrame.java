package com.university.course.view;

import com.university.course.model.Account;
import com.university.course.model.Role;
import com.university.course.service.AccountService;
import com.university.course.service.CourseCatalogService;
import com.university.course.service.EnrollmentService;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;

public final class AppFrame extends JFrame {
    private final AccountService accounts;
    private final CourseCatalogService catalog;
    private final EnrollmentService enrollments;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = Theme.panel(cards, Theme.PAGE);
    private final JLabel session = Theme.label(" ", 13, Font.PLAIN, Theme.WHITE);
    private final javax.swing.JButton signOut = Theme.button("Switch account", false);
    private final javax.swing.JButton open = Theme.button("Open workspace", true);
    private WorkspacePanel workspace;

    public AppFrame(AccountService accounts, CourseCatalogService catalog, EnrollmentService enrollments) {
        super("Course Selection System");
        this.accounts = accounts;
        this.catalog = catalog;
        this.enrollments = enrollments;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1040, 650);
        setMinimumSize(new Dimension(820, 550));
        setLocationRelativeTo(null);
        add(header(), BorderLayout.NORTH);
        body.add(login(), "login");
        add(body, BorderLayout.CENTER);
        getRootPane().setDefaultButton(open);
    }

    private JPanel header() {
        var bar = Theme.panel(new BorderLayout(18, 0), Theme.INK);
        bar.setBorder(Theme.padding(13, 28, 13, 22));
        bar.add(Theme.label("Course Selection System", 19, Font.BOLD, Theme.WHITE), BorderLayout.WEST);
        var actions = Theme.panel(new FlowLayout(FlowLayout.TRAILING, 12, 0), Theme.INK);
        actions.add(session);
        actions.add(signOut);
        signOut.setVisible(false);
        signOut.addActionListener(event -> {
            cards.show(body, "login");
            body.remove(workspace);
            workspace = null;
            session.setText(" ");
            signOut.setVisible(false);
            getRootPane().setDefaultButton(open);
        });
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private JPanel login() {
        var page = Theme.panel(new GridBagLayout(), Theme.PAGE);
        var card = Theme.panel(null, Theme.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(Theme.LINE), Theme.padding(29, 32, 29, 32)));

        var title = Theme.label("Choose a demo account", 25, Font.BOLD, Theme.INK);
        var details = Theme.label("Local profiles for students, lecturers, and administrators.", 13, Font.PLAIN, Theme.MUTED);
        var accountLabel = Theme.label("Account", 13, Font.BOLD, Theme.INK);
        var choices = new JComboBox<Account>();
        choices.setMaximumSize(new Dimension(385, 36));
        choices.setPreferredSize(new Dimension(385, 36));
        choices.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                Object display = value instanceof Account account ? account.role() + " · " + account : value;
                return super.getListCellRendererComponent(list, display, index, selected, focused);
            }
        });
        for (Role role : Role.values()) {
            accounts.listAccounts(role).forEach(choices::addItem);
        }
        accountLabel.setLabelFor(choices);
        open.addActionListener(event -> {
            if (choices.getSelectedItem() instanceof Account selected) {
                openWorkspace(selected);
            }
        });
        for (var component : new javax.swing.JComponent[]{title, details, accountLabel, choices, open}) {
            component.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(details);
        card.add(Box.createVerticalStrut(24));
        card.add(accountLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(choices);
        card.add(Box.createVerticalStrut(18));
        card.add(open);
        page.add(card);
        return page;
    }

    private void openWorkspace(Account account) {
        workspace = switch (account.role()) {
            case STUDENT -> new StudentPanel(account, catalog, enrollments);
            case LECTURER -> new LecturerPanel(account, catalog, enrollments);
            case ADMIN -> new AdminPanel(account, accounts, catalog);
        };
        body.add(workspace, "workspace");
        session.setText(account.role() + " · " + account);
        signOut.setVisible(true);
        getRootPane().setDefaultButton(null);
        cards.show(body, "workspace");
    }
}
