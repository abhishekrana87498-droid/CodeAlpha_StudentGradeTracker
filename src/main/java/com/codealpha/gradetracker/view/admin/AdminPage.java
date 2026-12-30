package com.codealpha.gradetracker.view.admin;

import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.service.*;
import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Admin only: manage accounts and read the audit log. */
public final class AdminPage extends JPanel {
    private record Data(List<User> users, List<AuditEntry> audit) { }

    private final AuthService auth;
    private final User actor;
    private final JFrame frame;
    private List<User> current = List.of();
    private final DefaultTableModel usersModel = readOnly("Username", "Name", "Role", "Status", "Password");
    private final DefaultTableModel auditModel = readOnly("Time", "User", "Action", "Item", "Details");
    private final JTable usersTable = new HoverTable(usersModel), auditTable = new HoverTable(auditModel);

    public AdminPage(AuthService auth, User actor, JFrame frame) {
        super(new BorderLayout(0, Theme.S3));
        this.auth = auth; this.actor = actor; this.frame = frame;
        setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S4, Theme.S4, Theme.S4));
        Theme.styleTable(usersTable);
        Theme.styleTable(auditTable);
        usersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton add = new JButton("+ Add user"), reset = new JButton("Reset password"), toggle = new JButton("Enable / Disable");
        add.addActionListener(e -> addUser());
        reset.addActionListener(e -> resetPassword());
        toggle.addActionListener(e -> toggleActive());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.S2, 0));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(reset);
        buttons.add(toggle);
        JPanel usersTab = new JPanel(new BorderLayout(0, Theme.S2));
        usersTab.setOpaque(false);
        usersTab.add(buttons, BorderLayout.NORTH);
        usersTab.add(Theme.scroll(usersTable));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Users and roles", usersTab);
        tabs.addTab("Audit log (latest 200)", Theme.scroll(auditTable));
        add(Theme.label("Admin", Font.BOLD, 24, Theme::text), BorderLayout.NORTH);
        add(tabs);
    }

    @Override protected void paintComponent(Graphics g) { g.setColor(Theme.bg()); g.fillRect(0, 0, getWidth(), getHeight()); }

    private static DefaultTableModel readOnly(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    public void refresh() {
        Async.run(() -> new Data(auth.users(actor), auth.recentAudit(actor, 200)), d -> {
            current = d.users();
            usersModel.setRowCount(0);
            for (User u : d.users())
                usersModel.addRow(new Object[]{u.username(), u.fullName(), u.role(), u.active() ? "Active" : "Disabled",
                        u.mustChangePassword() ? "Must change at next sign-in" : "Set"});
            auditModel.setRowCount(0);
            for (AuditEntry a : d.audit()) auditModel.addRow(new Object[]{a.time(), a.user(), a.action(), a.item(), a.details()});
        }, e -> Toast.show(frame, "Could not load admin data: " + e.getMessage()));
    }

    private User selected() {
        int r = usersTable.getSelectedRow();
        if (r < 0) { Toast.show(frame, "Select a user first"); return null; }
        return current.get(r);
    }

    private void run(java.util.function.Supplier<Object> work, String done) {
        Async.run(work, ok -> { Toast.show(frame, done); refresh(); },
                err -> JOptionPane.showMessageDialog(frame, err instanceof ValidationException ? err.getMessage()
                        : "Something went wrong: " + err.getMessage(), "Please check", JOptionPane.WARNING_MESSAGE));
    }

    private void addUser() {
        JTextField username = new JTextField(14), name = new JTextField(), password = new JTextField();
        JComboBox<Role> role = new JComboBox<>(new Role[]{Role.TEACHER, Role.ADMIN});
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Username")); form.add(username);
        form.add(new JLabel("Full name")); form.add(name);
        form.add(new JLabel("Role")); form.add(role);
        form.add(new JLabel("Temporary password")); form.add(password);
        if (JOptionPane.showConfirmDialog(frame, form, "Add user", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) return;
        run(() -> { auth.createUser(actor, username.getText(), name.getText(), (Role) role.getSelectedItem(), password.getText()); return null; },
                "User created. They must change the password at first sign-in.");
    }

    private void resetPassword() {
        User u = selected();
        if (u == null) return;
        String pw = JOptionPane.showInputDialog(frame, "New temporary password for " + u.username() + ":");
        if (pw == null) return;
        run(() -> { auth.resetPassword(actor, u.id(), pw); return null; }, "Password reset. " + u.username() + " must change it at next sign-in.");
    }

    private void toggleActive() {
        User u = selected();
        if (u == null) return;
        run(() -> { auth.setActive(actor, u.id(), !u.active()); return null; }, u.username() + (u.active() ? " disabled" : " enabled"));
    }
}
