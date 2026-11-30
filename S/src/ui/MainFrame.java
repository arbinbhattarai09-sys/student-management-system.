package ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import dao.StatsDAO;
import db.DBConnection;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.prefs.Preferences;

public class MainFrame extends JFrame {

    private static final Color NAVY = new Color(0x14213D);
    private static final Color AMBER = new Color(0xFFB703);
    private static final Color LIGHT_TEXT = new Color(0xB8C6E0);
    private static final Color GREEN = new Color(0x1D9E75);
    private static final Color RED = new Color(0xD92D20);

    // Remembers the dark mode choice on this computer
    private static final Preferences PREFS = Preferences.userNodeForPackage(MainFrame.class);

    private final JLabel countsLabel = new JLabel(" ");
    private final JLabel connectionLabel = new JLabel(" ");

    public MainFrame(String username, String role) {
        setTitle("Student Management System - " + username + " (" + role + ")");
        setSize(1000, 680);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);

        // ----- Tabs, each with a small icon -----
        DashboardPanel dashboardPanel = new DashboardPanel();
        StudentPanel studentPanel = new StudentPanel();
        CoursePanel coursePanel = new CoursePanel();
        GradePanel gradePanel = new GradePanel();
        AttendancePanel attendancePanel = new AttendancePanel();

        // Teachers can view students/courses but not change them
        if (!isAdmin) {
            disableEditButtons(studentPanel);
            disableEditButtons(coursePanel);
        }

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", new TabIcon(TabIcon.CHART), dashboardPanel);
        tabs.addTab("Students", new TabIcon(TabIcon.PEOPLE), studentPanel);
        tabs.addTab("Courses", new TabIcon(TabIcon.BOOK), coursePanel);
        tabs.addTab("Grades", new TabIcon(TabIcon.AWARD), gradePanel);
        tabs.addTab("Attendance", new TabIcon(TabIcon.CALENDAR), attendancePanel);

        // Reload the data whenever a tab is opened, and update the numbers at the bottom
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected == dashboardPanel) dashboardPanel.refresh();
            if (selected == gradePanel) gradePanel.refreshLists();
            if (selected == attendancePanel) attendancePanel.reload();
            refreshStatus();
        });

        add(buildWelcomeBar(username, role, isAdmin), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        refreshStatus();
        if (PREFS.getBoolean("darkMode", false)) {
            applyTheme(true);
        }
    }

    // ---------- Top: navy welcome bar ----------
    private JPanel buildWelcomeBar(String username, String role, boolean isAdmin) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(NAVY);
        bar.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel welcome = new JLabel("Welcome, " + username);
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 17f));
        welcome.setForeground(Color.WHITE);

        JLabel badge = new JLabel(role.toUpperCase());
        badge.setOpaque(true);
        badge.setBackground(AMBER);
        badge.setForeground(NAVY);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));
        badge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

        JPanel firstLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        firstLine.setOpaque(false);
        firstLine.add(welcome);
        firstLine.add(Box.createHorizontalStrut(10));
        firstLine.add(badge);

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH));
        if (!isAdmin) {
            today += "   ·   Students and courses are read-only";
        }
        JLabel dateLabel = new JLabel(today);
        dateLabel.setForeground(LIGHT_TEXT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        firstLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(firstLine);
        text.add(Box.createVerticalStrut(4));
        text.add(dateLabel);
        bar.add(text, BorderLayout.WEST);

        // Right side: dark mode switch, Change Password, Logout
        JCheckBox darkBox = new JCheckBox("Dark mode");
        darkBox.setOpaque(false);
        darkBox.setForeground(Color.WHITE);
        darkBox.setSelected(PREFS.getBoolean("darkMode", false));
        darkBox.addActionListener(e -> {
            PREFS.putBoolean("darkMode", darkBox.isSelected());
            applyTheme(darkBox.isSelected());
        });

        JButton changePasswordButton = new JButton("Change Password");
        changePasswordButton.addActionListener(e -> ChangePasswordDialog.open(this, username));

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> {
            dispose();
            applyTheme(false); // the login page always uses the light look
            new LoginFrame().setVisible(true);
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(darkBox);
        buttons.add(changePasswordButton);
        buttons.add(logoutButton);

        JPanel right = new JPanel(new GridBagLayout()); // centers the buttons vertically
        right.setOpaque(false);
        right.add(buttons);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ---------- Bottom: status bar ----------
    private JPanel buildStatusBar() {
        JPanel status = new JPanel(new BorderLayout());
        JPanel line = new JPanel(new BorderLayout());
        line.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        line.add(countsLabel, BorderLayout.WEST);
        line.add(connectionLabel, BorderLayout.EAST);
        status.add(new JSeparator(), BorderLayout.NORTH);
        status.add(line, BorderLayout.CENTER);
        return status;
    }

    // Counts students and courses in the background, and checks the database connection
    private void refreshStatus() {
        new SwingWorker<int[], Void>() {
            @Override
            protected int[] doInBackground() throws Exception {
                try (Connection con = DBConnection.getConnection()) {
                    // opening it is enough: it proves MySQL is reachable
                }
                StatsDAO stats = new StatsDAO();
                return new int[]{stats.countStudents(), stats.countCourses()};
            }

            @Override
            protected void done() {
                try {
                    int[] n = get();
                    countsLabel.setText(n[0] + " students   ·   " + n[1] + " courses");
                    connectionLabel.setText("Connected to MySQL");
                    connectionLabel.setIcon(new DotIcon(GREEN));
                } catch (Exception ex) {
                    countsLabel.setText(" ");
                    connectionLabel.setText("Not connected to MySQL");
                    connectionLabel.setIcon(new DotIcon(RED));
                }
            }
        }.execute();
    }

    // Switches every open window between the light and dark FlatLaf look
    private static void applyTheme(boolean dark) {
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
        } catch (UnsupportedLookAndFeelException ex) {
            ex.printStackTrace();
            return;
        }
        for (Window window : Window.getWindows()) {
            SwingUtilities.updateComponentTreeUI(window);
        }
    }

    // Finds the Add / Update / Delete buttons inside a panel and disables them
    private void disableEditButtons(Container container) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof JButton button) {
                String text = button.getText();
                if (text.equals("Add") || text.equals("Update") || text.equals("Delete")) {
                    button.setEnabled(false);
                    button.setToolTipText("Only ADMIN can do this");
                }
            } else if (comp instanceof Container inner) {
                disableEditButtons(inner); // look inside nested panels
            }
        }
    }

    // ---------- Small drawn icons ----------

    // Tab icons drawn with lines, in the tab's text color (so they work in dark mode too)
    private static class TabIcon implements Icon {
        static final int CHART = 0, PEOPLE = 1, BOOK = 2, AWARD = 3, CALENDAR = 4;
        private final int type;

        TabIcon(int type) {
            this.type = type;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);
            switch (type) {
                case CHART -> {                       // three bars
                    g2.fillRoundRect(2, 9, 3, 6, 1, 1);
                    g2.fillRoundRect(7, 5, 3, 10, 1, 1);
                    g2.fillRoundRect(12, 1, 3, 14, 1, 1);
                }
                case PEOPLE -> {                      // two people
                    g2.drawOval(2, 2, 5, 5);
                    g2.drawArc(0, 9, 9, 10, 0, 180);
                    g2.drawOval(10, 4, 4, 4);
                    g2.drawArc(9, 10, 7, 8, 0, 180);
                }
                case BOOK -> {                        // an open book
                    g2.drawRoundRect(1, 3, 6, 11, 2, 2);
                    g2.drawRoundRect(9, 3, 6, 11, 2, 2);
                }
                case AWARD -> {                       // a medal for grades
                    g2.drawOval(4, 1, 8, 8);
                    g2.drawPolyline(new int[]{6, 5, 8, 11, 10}, new int[]{9, 15, 13, 15, 9}, 5);
                }
                default -> {                          // a calendar with a tick for attendance
                    g2.drawRoundRect(1, 3, 14, 12, 3, 3);
                    g2.drawLine(5, 1, 5, 4);
                    g2.drawLine(11, 1, 11, 4);
                    g2.drawPolyline(new int[]{5, 7, 11}, new int[]{10, 12, 7}, 3);
                }
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }

    // A small colored dot for the connection status
    private static class DotIcon implements Icon {
        private final Color color;

        DotIcon(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(x + 1, y + 2, 8, 8);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }
}