package ui;

import dao.AttendanceDAO;
import dao.EnrollmentDAO;
import dao.StudentDAO;
import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.Student;

public class StudentHomeFrame extends JFrame {

    public StudentHomeFrame(int studentId, String username) {
        setTitle("Student Portal");
        setSize(800, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Find this student's record
        Student student = null;
        for (Student s : new StudentDAO().getAll()) {
            if (s.getId() == studentId) {
                student = s;
                break;
            }
        }

        // ----- Top bar: student info + Change Password + Logout -----
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        String info;
        if (student == null) {
            info = "Student record not found";
        } else {
            String major = (student.getMajor() == null || student.getMajor().isEmpty())
                    ? "-" : student.getMajor();
            info = "Welcome, " + student.getName() + "   |   " + student.getStudentNo() + "   |   " + major;
        }
        JLabel welcome = new JLabel(info);
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 16f));
        topBar.add(welcome, BorderLayout.WEST);

        JButton changePasswordButton = new JButton("Change Password");
        changePasswordButton.addActionListener(e -> ChangePasswordDialog.open(this, username));

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(changePasswordButton);
        buttons.add(logoutButton);
        topBar.add(buttons, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // ----- Center: my courses and grades (read-only) -----
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Code", "Title", "Credits", "Grade", "Attendance"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        EnrollmentDAO enrollmentDAO = new EnrollmentDAO();
        Map<Integer, Integer> attendance = new AttendanceDAO().getPercentByEnrollment(studentId);
        int totalCredits = 0;
        for (Object[] r : enrollmentDAO.getByStudent(studentId)) {
            String grade = (r[4] == null) ? "-" : (String) r[4];
            Integer percent = attendance.get((Integer) r[0]); // r[0] is the enrollment id
            String attendanceText = (percent == null) ? "-" : percent + "%";
            model.addRow(new Object[]{r[1], r[2], r[3], grade, attendanceText});
            totalCredits += (int) r[3];
        }

        JTable table = new JTable(model);
        table.setRowHeight(24);
        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 15, 0, 15),
                BorderFactory.createTitledBorder("My Courses & Grades")));
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // ----- Bottom: total credits + GPA -----
        double gpa = enrollmentDAO.calculateGPA(studentId);
        String gpaText = (gpa < 0) ? "N/A" : String.format("%.2f / 4.5", gpa);
        JLabel summary = new JLabel("Total credits: " + totalCredits + "     GPA: " + gpaText);
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 16f));

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBorder(BorderFactory.createEmptyBorder(5, 15, 10, 15));
        bottom.add(summary);
        add(bottom, BorderLayout.SOUTH);
    }
}
