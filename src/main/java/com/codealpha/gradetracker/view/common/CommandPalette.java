package com.codealpha.gradetracker.view.common;

import java.awt.*;
import java.awt.event.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Ctrl+K: type to filter, Up/Down to choose, Enter to run, Esc to close. */
public final class CommandPalette {
    public record Action(String name, Runnable run) { }

    private interface Changed extends DocumentListener {
        void changed();
        @Override default void insertUpdate(DocumentEvent e) { changed(); }
        @Override default void removeUpdate(DocumentEvent e) { changed(); }
        @Override default void changedUpdate(DocumentEvent e) { changed(); }
    }

    private CommandPalette() { }

    public static void show(JFrame owner, List<Action> actions) {
        JDialog dialog = new JDialog(owner);
        dialog.setUndecorated(true);
        JTextField field = new JTextField();
        field.putClientProperty("JTextField.placeholderText", "Type a command...");
        DefaultListModel<Action> model = new DefaultListModel<>();
        JList<Action> list = new JList<>(model);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, ((Action) v).name(), i, s, f);
            }
        });
        Runnable refill = () -> {
            String q = field.getText().trim().toLowerCase();
            model.clear();
            actions.stream().filter(a -> a.name().toLowerCase().contains(q)).forEach(model::addElement);
            if (!model.isEmpty()) list.setSelectedIndex(0);
        };
        Runnable execute = () -> {
            Action a = list.getSelectedValue();
            dialog.dispose();
            if (a != null) a.run().run();
        };
        field.getDocument().addDocumentListener((Changed) refill::run);
        bind(field, "ENTER", execute);
        bind(field, "ESCAPE", dialog::dispose);
        bind(field, "DOWN", () -> list.setSelectedIndex(Math.min(model.size() - 1, list.getSelectedIndex() + 1)));
        bind(field, "UP", () -> list.setSelectedIndex(Math.max(0, list.getSelectedIndex() - 1)));
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) execute.run(); }
        });
        dialog.addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent e) { dialog.dispose(); }
        });

        JPanel p = new JPanel(new BorderLayout(0, Theme.S2));
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.accent()),
                BorderFactory.createEmptyBorder(Theme.S2, Theme.S2, Theme.S2, Theme.S2)));
        p.add(field, BorderLayout.NORTH);
        p.add(new JScrollPane(list));
        dialog.setContentPane(p);
        dialog.setSize(460, 300);
        dialog.setLocation(owner.getX() + (owner.getWidth() - 460) / 2, owner.getY() + 120);
        refill.run();
        dialog.setVisible(true);
        field.requestFocusInWindow();
    }

    private static void bind(JComponent c, String key, Runnable r) {
        c.getInputMap().put(KeyStroke.getKeyStroke(key), key);
        c.getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        });
    }
}
