package ui;

import dao.UserDAO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.prefs.Preferences;
import javax.swing.*;

public class LoginFrame extends JFrame {

    private static final Color NAVY = new Color(0x14213D);
    private static final Color AMBER = new Color(0xFFB703);
    private static final Color LIGHT_TEXT = new Color(0xB8C6E0);
    private static final Color GREY_TEXT = new Color(0x5B667A);
    private static final Color ERROR_RED = new Color(0xD92D20);

    private static final int MAX_TRIES = 5;      // wrong passwords allowed in a row
    private static final int LOCK_SECONDS = 30;  // wait time after too many tries

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JCheckBox rememberBox = new JCheckBox("Remember my username");
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("Sign in");

    // Remembers the last username on this computer
    private final Preferences prefs = Preferences.userNodeForPackage(LoginFrame.class);

    private int failedTries = 0;

    public LoginFrame() {
        setTitle("Student Management System - Login");
        setSize(820, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.add(buildBrandPanel(), BorderLayout.WEST);
        content.add(buildFormPanel(), BorderLayout.CENTER);
        setContentPane(content);

        // Fill in the remembered username, then put the cursor in the right box
        String savedUser = prefs.get("username", "");
        usernameField.setText(savedUser);
        rememberBox.setSelected(!savedUser.isEmpty());
        JComponent firstFocus = savedUser.isEmpty() ? usernameField : passwordField;
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                firstFocus.requestFocusInWindow();
            }
        });
    }

    // ---------- Left side: navy panel with the app name ----------
    private JPanel buildBrandPanel() {
        JPanel brand = new JPanel(new BorderLayout());
        brand.setBackground(NAVY);
        brand.setPreferredSize(new Dimension(330, 0));
        brand.setBorder(BorderFactory.createEmptyBorder(48, 40, 40, 36));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel tag = new JLabel("JAVA PROGRAMMING PROJECT");
        tag.setFont(font(Font.BOLD, 12f));
        tag.setForeground(AMBER);

        JLabel title = new JLabel("<html>Student<br>Management<br>System</html>");
        title.setFont(font(Font.BOLD, 30f));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("<html>Students, courses, grades<br>and GPA in one place.</html>");
        subtitle.setFont(font(Font.PLAIN, 15f));
        subtitle.setForeground(LIGHT_TEXT);

        top.add(tag);
        top.add(Box.createVerticalStrut(14));
        top.add(title);
        top.add(Box.createVerticalStrut(14));
        top.add(subtitle);
        brand.add(top, BorderLayout.NORTH);

        JLabel footer = new JLabel("Bhattarai Arbin  ·  Sejong University");
        footer.setFont(font(Font.PLAIN, 12f));
        footer.setForeground(LIGHT_TEXT);
        brand.add(footer, BorderLayout.SOUTH);
        return brand;
    }

    // ---------- Right side: the sign-in form ----------
    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout()); // keeps the form in the middle
        outer.setBackground(Color.WHITE);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(font(Font.BOLD, 26f));
        welcome.setForeground(NAVY);

        JLabel hint = new JLabel("Sign in to your account");
        hint.setFont(font(Font.PLAIN, 14f));
        hint.setForeground(GREY_TEXT);

        // FlatLaf extras: grey hint text, an icon inside each box, and an eye button
        usernameField.putClientProperty("JTextField.placeholderText", "Enter your username");
        usernameField.putClientProperty("JTextField.leadingIcon", new FieldIcon(false));
        passwordField.putClientProperty("JTextField.placeholderText", "Enter your password");
        passwordField.putClientProperty("JTextField.leadingIcon", new FieldIcon(true));
        passwordField.putClientProperty("JPasswordField.showRevealButton", true);

        rememberBox.setOpaque(false);
        rememberBox.setFont(font(Font.PLAIN, 13f));
        rememberBox.setForeground(GREY_TEXT);

        errorLabel.setFont(font(Font.PLAIN, 13f));
        errorLabel.setForeground(ERROR_RED);

        loginButton.setFont(font(Font.BOLD, 15f));
        loginButton.addActionListener(e -> login());
        getRootPane().setDefaultButton(loginButton); // Enter key = Sign in

        form.add(left(welcome));
        form.add(Box.createVerticalStrut(4));
        form.add(left(hint));
        form.add(Box.createVerticalStrut(26));
        form.add(left(fieldLabel("Username")));
        form.add(Box.createVerticalStrut(6));
        form.add(sized(usernameField, 38));
        form.add(Box.createVerticalStrut(16));
        form.add(left(fieldLabel("Password")));
        form.add(Box.createVerticalStrut(6));
        form.add(sized(passwordField, 38));
        form.add(Box.createVerticalStrut(10));
        form.add(left(rememberBox));
        form.add(Box.createVerticalStrut(8));
        form.add(sized(errorLabel, 20));
        form.add(Box.createVerticalStrut(8));
        form.add(sized(loginButton, 42));

        outer.add(form);
        return outer;
    }

    // ---------- Signing in ----------

    // What the background check found: the role, and the student id for students
    private record LoginResult(String role, int studentId) {}

    private void login() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter your username and password.");
            return;
        }

        setBusy(true);
        showError(" ");

        // Checking the password takes a moment (600,000 hashing rounds), so it runs
        // in the background and the window doesn't freeze
        new SwingWorker<LoginResult, Void>() {
            @Override
            protected LoginResult doInBackground() throws SQLException {
                UserDAO userDAO = new UserDAO();
                String role = userDAO.login(username, password);
                int studentId = -1;
                if ("STUDENT".equalsIgnoreCase(role)) {
                    studentId = userDAO.getStudentId(username);
                }
                return new LoginResult(role, studentId);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    loginFinished(username, get());
                } catch (InterruptedException | ExecutionException ex) {
                    // The database could not be reached: say so, instead of "wrong password"
                    ex.printStackTrace();
                    showError("Can't reach the database. Is MySQL running?");
                }
            }
        }.execute();
    }

    private void loginFinished(String username, LoginResult result) {
        if (result.role() == null) {
            failedTries++;
            passwordField.setText("");
            passwordField.requestFocusInWindow();
            if (failedTries >= MAX_TRIES) {
                lockForAWhile();
            } else {
                int left = MAX_TRIES - failedTries;
                showError("Wrong username or password. " + left + (left == 1 ? " try" : " tries") + " left.");
            }
            return;
        }

        if ("STUDENT".equalsIgnoreCase(result.role()) && result.studentId() == -1) {
            showError("This student account isn't linked to a student record.");
            return;
        }

        // Remember (or forget) the username for next time
        if (rememberBox.isSelected()) {
            prefs.put("username", username);
        } else {
            prefs.remove("username");
        }

        if ("STUDENT".equalsIgnoreCase(result.role())) {
            new StudentHomeFrame(result.studentId(), username).setVisible(true); // student's own page
        } else {
            new MainFrame(username, result.role()).setVisible(true);             // ADMIN and TEACHER
        }
        dispose(); // close the login window
    }

    // After too many wrong tries, block signing in and count down
    private void lockForAWhile() {
        loginButton.setEnabled(false);
        final int[] secondsLeft = {LOCK_SECONDS};
        showError("Too many wrong tries. Please wait " + secondsLeft[0] + " seconds.");

        Timer timer = new Timer(1000, null);
        timer.addActionListener(e -> {
            secondsLeft[0]--;
            if (secondsLeft[0] > 0) {
                showError("Too many wrong tries. Please wait " + secondsLeft[0] + " seconds.");
            } else {
                timer.stop();
                failedTries = 0;
                loginButton.setEnabled(true);
                showError(" ");
            }
        });
        timer.start();
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Signing in..." : "Sign in");
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }

    // ---------- Small helpers ----------

    private static Font font(int style, float size) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font("SansSerif", Font.PLAIN, 13);
        }
        return base.deriveFont(style, size);
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(Font.BOLD, 13f));
        label.setForeground(NAVY);
        return label;
    }

    // Lines a component up on the left edge of the form
    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    // Gives a box the form's width (320) and the given height
    private static JComponent sized(JComponent c, int height) {
        Dimension d = new Dimension(320, height);
        c.setPreferredSize(d);
        c.setMaximumSize(d);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    // A small grey person (username) or padlock (password) drawn inside the box
    private static class FieldIcon implements Icon {
        private final boolean lock;

        FieldIcon(boolean lock) {
            this.lock = lock;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x8A94A6));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);
            if (lock) {
                g2.drawArc(4, 1, 8, 9, 0, 180);      // the loop on top
                g2.drawLine(4, 5, 4, 7);
                g2.drawLine(12, 5, 12, 7);
                g2.drawRoundRect(2, 7, 12, 8, 3, 3);  // the body
                g2.fill(new Ellipse2D.Double(7, 10, 2, 2));
            } else {
                g2.drawOval(5, 1, 6, 6);              // head
                g2.drawArc(2, 9, 12, 12, 0, 180);     // shoulders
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
}