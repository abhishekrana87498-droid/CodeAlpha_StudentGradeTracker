package com.codealpha.gradetracker.controller;

import com.codealpha.gradetracker.config.*;
import com.codealpha.gradetracker.model.*;
import com.codealpha.gradetracker.repository.*;
import com.codealpha.gradetracker.repository.sqlite.*;
import com.codealpha.gradetracker.service.*;
import com.codealpha.gradetracker.view.AppFrame;
import com.codealpha.gradetracker.view.admin.AdminPage;
import com.codealpha.gradetracker.view.analytics.AnalyticsPage;
import com.codealpha.gradetracker.view.auth.LoginFrame;
import com.codealpha.gradetracker.view.auth.PasswordDialog;
import com.codealpha.gradetracker.view.common.*;
import com.codealpha.gradetracker.view.dashboard.DashboardPage;
import com.codealpha.gradetracker.view.grades.GradesPage;
import com.codealpha.gradetracker.view.students.StudentsPage;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Wires repositories, services and pages; handles sign-in, roles and navigation. */
public final class AppController {
    private final AtomicReference<User> current = new AtomicReference<>();
    private AuthService auth;
    private AnalyticsService analytics;
    private GradebookService gradebook;
    private StudentService studentService;
    private MarkService markService;
    private SubjectService subjectService;
    private SampleDataService sample;

    public void start() {
        Theme.install();
        ConnectionProvider provider = new ConnectionProvider(AppConfig.DB_FILE);
        DatabaseInitializer.migrate(provider);
        StudentRepository students = new SqliteStudentRepository();
        CatalogRepository catalog = new SqliteCatalogRepository();
        MarkRepository marks = new SqliteMarkRepository();
        AuditRepository audit = new SqliteAuditRepository();
        Supplier<Long> actor = () -> { User u = current.get(); return u == null ? null : u.id(); };
        analytics = new AnalyticsService(provider, students, catalog, marks, new SqliteGradeScaleRepository());
        gradebook = new GradebookService(provider, catalog, marks);
        studentService = new StudentService(provider, students, audit, actor);
        markService = new MarkService(provider, catalog, marks, audit, actor);
        subjectService = new SubjectService(provider, catalog, audit, actor);
        auth = new AuthService(provider, new SqliteUserRepository(), audit);
        sample = new SampleDataService(provider, students, catalog, marks);

        Preferences prefs = Preferences.userNodeForPackage(AppController.class);
        if (!prefs.getBoolean("sampleOffered", false)) {   // first run: demo data so every page has content
            sample.seed();
            prefs.putBoolean("sampleOffered", true);
        }
        auth.seedDefaults();
        SwingUtilities.invokeLater(this::showLogin);
    }

    private void showLogin() {
        current.set(null);
        new LoginFrame(auth, this::signedIn).setVisible(true);
    }

    /** Forces a password change when required, then opens the app. */
    private void signedIn(User user) {
        User u = user;
        while (u.mustChangePassword()) {
            Optional<char[][]> pw = PasswordDialog.ask(null, "Welcome, " + u.fullName() + ". Choose a new password to continue.");
            if (pw.isEmpty()) { showLogin(); return; }
            try {
                auth.changePassword(u, pw.get()[0], pw.get()[1]);
                u = new User(u.id(), u.username(), u.fullName(), u.role(), u.active(), false);
            } catch (ValidationException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Please check", JOptionPane.WARNING_MESSAGE);
            }
        }
        current.set(u);
        open(u);
    }

    private void open(User user) {
        AppFrame frame = new AppFrame();
        UndoManager undo = new UndoManager();
        List<Runnable> refreshers = new ArrayList<>();
        Runnable changed = () -> refreshers.forEach(Runnable::run);

        DashboardPage dashboard = new DashboardPage(analytics::dashboard, () -> {
            boolean loaded = sample.seed();
            if (loaded) SwingUtilities.invokeLater(changed);
            return loaded;
        }, frame);
        dashboard.setUserName(user.fullName());
        StudentsPage studentsPage = new StudentsPage(analytics, studentService, gradebook, markService, undo, frame, changed);
        GradesPage gradesPage = new GradesPage(studentService, gradebook, markService, subjectService, frame, changed);
        AnalyticsPage analyticsPage = new AnalyticsPage(analytics, frame);
        refreshers.add(dashboard::refresh);
        refreshers.add(studentsPage::refresh);
        refreshers.add(gradesPage::refresh);
        refreshers.add(analyticsPage::refresh);

        frame.addPage("dashboard", "Dashboard", dashboard);
        frame.addPage("students", "Students", studentsPage);
        frame.addPage("grades", "Grade Entry", gradesPage);
        frame.addPage("analytics", "Analytics", analyticsPage);
        if (user.role() == Role.ADMIN) {
            AdminPage admin = new AdminPage(auth, user, frame);
            refreshers.add(admin::refresh);
            frame.addPage("admin", "Admin", admin);
        }

        Runnable undoAction = () -> Async.run(undo::undo, label -> {
            Toast.show(frame, label.map(l -> "Undid: " + l).orElse("Nothing to undo"));
            if (label.isPresent()) changed.run();
        }, e -> Toast.show(frame, "Could not undo: " + e.getMessage()));
        Runnable changePassword = () -> PasswordDialog.ask(frame, "Change your password").ifPresent(pw -> {
            try {
                auth.changePassword(user, pw[0], pw[1]);
                Toast.show(frame, "Password changed");
            } catch (ValidationException e) {
                JOptionPane.showMessageDialog(frame, e.getMessage(), "Please check", JOptionPane.WARNING_MESSAGE);
            }
        });
        Runnable signOut = () -> { showLogin(); frame.dispose(); };
        frame.setUser(user.fullName() + "  |  " + user.role(), signOut);
        frame.setProfile(user.fullName(), user.role().name());
        frame.bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undo", undoAction);

        List<CommandPalette.Action> actions = new ArrayList<>();
        actions.add(new CommandPalette.Action("Go to Dashboard", () -> frame.show("dashboard")));
        actions.add(new CommandPalette.Action("Go to Students", () -> frame.show("students")));
        actions.add(new CommandPalette.Action("Go to Grade Entry", () -> frame.show("grades")));
        actions.add(new CommandPalette.Action("Go to Analytics", () -> frame.show("analytics")));
        if (user.role() == Role.ADMIN) actions.add(new CommandPalette.Action("Go to Admin", () -> frame.show("admin")));
        actions.add(new CommandPalette.Action("Undo last action", undoAction));
        actions.add(new CommandPalette.Action("Change my password", changePassword));
        actions.add(new CommandPalette.Action("Sign out", signOut));
        actions.add(new CommandPalette.Action("Toggle light / dark theme", frame::toggleTheme));
        actions.add(new CommandPalette.Action("Toggle reduce motion", () -> Theme.setReduceMotion(!Theme.reduceMotion())));
        actions.add(new CommandPalette.Action("Load sample data", dashboard::loadSample));
        frame.setActions(actions);

        frame.setVisible(true);
        frame.show("dashboard");
        changed.run();
    }
}
