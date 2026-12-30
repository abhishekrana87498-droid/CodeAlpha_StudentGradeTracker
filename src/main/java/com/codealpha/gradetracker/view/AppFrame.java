package com.codealpha.gradetracker.view;

import com.codealpha.gradetracker.view.common.*;
import java.awt.*;
import java.awt.event.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

/** App shell: sidebar with a sliding indicator, top bar with command search and theme toggle, fading page switches. */
public final class AppFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = Theme.backdrop(cards);
    private final Map<String, JButton> nav = new LinkedHashMap<>();
    private final Sidebar sidebar = new Sidebar();
    private final Overlay overlay = new Overlay();
    private List<CommandPalette.Action> actions = List.of();
    private JButton selected;
    private double indicatorY;
    private boolean firstShow = true;
    private final JLabel userLabel = new JLabel();
    private final JLabel pageTitle = Theme.label("", Font.BOLD, 20, Theme::text);
    private final JButton signOut = new JButton("Sign out");

    private final class Sidebar extends JPanel {
        Sidebar() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(Theme.S4, Theme.S3, Theme.S3, Theme.S3));
            setPreferredSize(new Dimension(220, 0));
            JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            brand.setOpaque(false);
            brand.setAlignmentX(Component.LEFT_ALIGNMENT);
            brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            brand.add(new LogoMark());
            brand.add(Theme.label("CodeAlpha", Font.BOLD, 19, Theme::text));
            add(brand);
            add(Box.createVerticalStrut(Theme.S4));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.surface());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Theme.border());
            g2.fillRect(getWidth() - 1, 0, 1, getHeight());
            if (selected != null) {
                g2.setColor(Theme.accentSoft());
                g2.fillRoundRect(Theme.S3, (int) indicatorY, getWidth() - 2 * Theme.S3, selected.getHeight(), 12, 12);
                g2.setColor(Theme.accent());
                g2.fillRoundRect(6, (int) indicatorY + 8, 4, selected.getHeight() - 16, 4, 4);
            }
            g2.dispose();
        }
    }

    private static final class LogoMark extends JComponent {
        LogoMark() { setPreferredSize(new Dimension(36, 36)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x4F46E5), 36, 36, new Color(0x9333EA)));
            g2.fillRoundRect(0, 0, 36, 36, 12, 12);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(Font.BOLD, 20));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("C", (36 - fm.stringWidth("C")) / 2, (36 + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    private static final class Overlay extends JComponent {
        private float alpha;

        void fade(int ms) {
            setVisible(true);
            Animator.run(ms, p -> {
                alpha = (float) (1 - p);
                repaint();
                if (p >= 1) setVisible(false);
            }, null);
        }

        @Override protected void paintComponent(Graphics g) {
            Color c = Theme.bg();
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (alpha * 217)));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    public AppFrame() {
        super("CodeAlpha | Student Grade Tracker");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        setGlassPane(overlay);

        JTextField search = new JTextField();
        search.putClientProperty("JTextField.placeholderText", "Search or run a command...   Ctrl+K");
        search.setEditable(false);
        search.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { palette(); }
        });
        JButton theme = new JButton("Light / Dark");
        theme.addActionListener(e -> toggleTheme());
        JPanel top = Theme.backdrop(new BorderLayout(Theme.S3, 0));
        top.setBorder(BorderFactory.createEmptyBorder(Theme.S3, Theme.S4, Theme.S3, Theme.S4));
        top.add(pageTitle, BorderLayout.WEST);
        top.add(search);
        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.S2, 0));
        east.setOpaque(false);
        east.add(userLabel);
        east.add(signOut);
        east.add(theme);
        top.add(east, BorderLayout.EAST);

        JPanel right = new JPanel(new BorderLayout());
        right.add(top, BorderLayout.NORTH);
        right.add(content);
        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar, BorderLayout.WEST);
        root.add(right);
        setContentPane(root);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.CTRL_DOWN_MASK), "palette");
        getRootPane().getActionMap().put("palette", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { palette(); }
        });
        setSize(1280, 760);
        setLocationRelativeTo(null);
    }

    public void addPage(String key, String title, JComponent page) {
        JButton b = new JButton(title);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setIcon(Icons.of(switch (key) { case "dashboard" -> "dashboard"; case "students" -> "students"; case "grades" -> "grades";
            case "analytics" -> "analytics"; case "admin" -> "admin"; default -> "dot"; }, 18));
        b.setIconTextGap(12);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.addActionListener(e -> show(key));
        nav.put(key, b);
        sidebar.add(b);
        sidebar.add(Box.createVerticalStrut(Theme.S1));
        content.add(page, key);
    }

    /** Call after the frame is visible so the indicator knows where the button is. */
    public void show(String key) {
        JButton b = nav.get(key);
        pageTitle.setText(b.getText());
        cards.show(content, key);
        for (Component c : content.getComponents()) if (c.isVisible() && c instanceof Container page) revealCards(page, new int[]{0});
        if (!firstShow) overlay.fade(220);
        firstShow = false;
        selected = b;
        sidebar.validate();
        double from = indicatorY, to = b.getY();
        Animator.run(220, p -> { indicatorY = from + (to - from) * p; sidebar.repaint(); }, null);
    }

    public void setActions(List<CommandPalette.Action> actions) { this.actions = actions; }

    public void toggleTheme() {
        Theme.toggle();
        overlay.fade(250);
    }

    private void palette() { CommandPalette.show(this, actions); }

    public void bindKey(KeyStroke key, String name, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        getRootPane().getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    public void setUser(String text, Runnable onSignOut) {
        userLabel.setText(text);
        for (ActionListener l : signOut.getActionListeners()) signOut.removeActionListener(l);
        signOut.addActionListener(e -> onSignOut.run());
    }

    private static void revealCards(Container parent, int[] order) {
        for (Component c : parent.getComponents()) {
            if (c instanceof Card card) card.reveal(order[0]++ * 70);
            else if (c instanceof Container inner) revealCards(inner, order);
        }
    }

    /** Fills the profile card at the bottom of the sidebar. Call after all pages are added. */
    public void setProfile(String name, String role) {
        userLabel.setVisible(false);
        JPanel card = new JPanel(new BorderLayout(10, 0));
        card.setOpaque(false);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        JPanel words = new JPanel(new GridLayout(2, 1));
        words.setOpaque(false);
        words.add(Theme.label(name, Font.BOLD, 13, Theme::text));
        words.add(Theme.label(role, Font.PLAIN, 11, Theme::muted));
        card.add(new Avatar(name, 36), BorderLayout.WEST);
        card.add(words);
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(card);
        sidebar.revalidate();
    }
}
