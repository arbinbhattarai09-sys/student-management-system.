package ui;

import dao.CourseDAO;
import dao.EnrollmentDAO;
import dao.StudentDAO;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.Course;
import model.Student;

public class GradePanel extends JPanel {
    private static final String[] GRADES = {"A+", "A", "B+", "B", "C+", "C", "D+", "D", "F"};

    private final StudentDAO studentDAO = new StudentDAO();
    private final CourseDAO courseDAO = new CourseDAO();
    private final EnrollmentDAO enrollmentDAO = new EnrollmentDAO();

    private final JComboBox<Student> studentBox = new JComboBox<>();
    private final JComboBox<Course> courseBox = new JComboBox<>();
    private final JComboBox<String> gradeBox = new JComboBox<>(GRADES);
    private final JLabel gpaLabel = new JLabel("GPA: -");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Enrollment ID", "Code", "Title", "Credits", "Grade"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int column) {
            // Enrollment ID and Credits sort as numbers, the rest as text
            return (column == 0 || column == 3) ? Integer.class : String.class;
        }
    };
    private final JTable table = new JTable(tableModel);

    public GradePanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Show students as "25013367 - Bhattarai Arbin" in the dropdown
        studentBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Student s) {
                    setText(s.getStudentNo() + " - " + s.getName());
                }
                return this;
            }
        });

        // ----- Top: choose student + course, then Enroll -----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton enrollButton = new JButton("Enroll");
        top.add(new JLabel("Student:"));
        top.add(studentBox);
        top.add(new JLabel("Course:"));
        top.add(courseBox);
        top.add(enrollButton);
        add(top, BorderLayout.NORTH);

        // ----- Center: the student's courses -----
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true); // click a column header to sort
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ----- Bottom: grade controls + transcript/export + GPA -----
        JPanel bottom = new JPanel(new BorderLayout());
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton setGradeButton = new JButton("Set Grade");
        JButton removeButton = new JButton("Remove Enrollment");
        JButton transcriptButton = new JButton("Transcript");
        JButton exportButton = new JButton("Export CSV");
        controls.add(new JLabel("Grade:"));
        controls.add(gradeBox);
        controls.add(setGradeButton);
        controls.add(removeButton);
        controls.add(transcriptButton);
        controls.add(exportButton);
        bottom.add(controls, BorderLayout.WEST);

        gpaLabel.setFont(gpaLabel.getFont().deriveFont(Font.BOLD, 16f));
        gpaLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        bottom.add(gpaLabel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        // ----- Actions -----
        studentBox.addActionListener(e -> loadEnrollments());
        enrollButton.addActionListener(e -> enroll());
        setGradeButton.addActionListener(e -> setGrade());
        removeButton.addActionListener(e -> removeEnrollment());
        transcriptButton.addActionListener(e -> showTranscript());
        exportButton.addActionListener(e -> exportCsv());

        refreshLists();
    }

    // Reloads students and courses (called every time the Grades tab is opened)
    public void refreshLists() {
        Student current = (Student) studentBox.getSelectedItem();
        int keepId = (current == null) ? -1 : current.getId();

        studentBox.removeAllItems();
        for (Student s : studentDAO.getAll()) {
            studentBox.addItem(s);
            if (s.getId() == keepId) studentBox.setSelectedItem(s);
        }

        courseBox.removeAllItems();
        for (Course c : courseDAO.getAll()) {
            courseBox.addItem(c);
        }

        loadEnrollments();
    }

    private void loadEnrollments() {
        tableModel.setRowCount(0);
        Student s = (Student) studentBox.getSelectedItem();
        if (s == null) {
            gpaLabel.setText("GPA: -");
            return;
        }

        for (Object[] row : enrollmentDAO.getByStudent(s.getId())) {
            if (row[4] == null) row[4] = "-"; // no grade yet
            tableModel.addRow(row);
        }

        double gpa = enrollmentDAO.calculateGPA(s.getId());
        gpaLabel.setText(gpa < 0 ? "GPA: N/A" : String.format("GPA: %.2f / 4.5", gpa));
    }

    private void enroll() {
        Student s = (Student) studentBox.getSelectedItem();
        Course c = (Course) courseBox.getSelectedItem();
        if (s == null || c == null) {
            JOptionPane.showMessageDialog(this, "Add students and courses first.");
            return;
        }
        if (enrollmentDAO.enroll(s.getId(), c.getId())) {
            loadEnrollments();
        } else {
            JOptionPane.showMessageDialog(this, "This student is already enrolled in that course.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setGrade() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a course in the table first.");
            return;
        }
        int row = table.convertRowIndexToModel(viewRow); // screen row -> real data row
        int enrollmentId = (int) tableModel.getValueAt(row, 0);
        String grade = (String) gradeBox.getSelectedItem();
        if (enrollmentDAO.setGrade(enrollmentId, grade)) {
            loadEnrollments();
        } else {
            JOptionPane.showMessageDialog(this, "Could not set grade.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeEnrollment() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a course in the table first.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove this course from the student?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        int row = table.convertRowIndexToModel(viewRow); // screen row -> real data row
        int enrollmentId = (int) tableModel.getValueAt(row, 0);
        if (enrollmentDAO.delete(enrollmentId)) {
            loadEnrollments();
        } else {
            JOptionPane.showMessageDialog(this, "Could not remove enrollment.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ----- Transcript: a formatted summary in a popup -----
    private void showTranscript() {
        Student s = (Student) studentBox.getSelectedItem();
        if (s == null) {
            JOptionPane.showMessageDialog(this, "Select a student first.");
            return;
        }

        List<Object[]> rows = enrollmentDAO.getByStudent(s.getId());
        String line = "-".repeat(51) + "\n";
        StringBuilder sb = new StringBuilder();
        sb.append("STUDENT TRANSCRIPT\n");
        sb.append("=".repeat(51)).append("\n");
        sb.append("Student No : ").append(s.getStudentNo()).append("\n");
        sb.append("Name       : ").append(s.getName()).append("\n");
        sb.append("Major      : ").append(s.getMajor() == null ? "-" : s.getMajor()).append("\n");
        sb.append(line);
        sb.append(String.format("%-8s %-28s %7s %5s%n", "Code", "Title", "Credits", "Grade"));
        sb.append(line);

        int totalCredits = 0;
        for (Object[] r : rows) {
            String title = (String) r[2];
            if (title.length() > 28) title = title.substring(0, 25) + "...";
            String grade = (r[4] == null) ? "-" : (String) r[4];
            int credits = (int) r[3];
            sb.append(String.format("%-8s %-28s %7d %5s%n", r[1], title, credits, grade));
            totalCredits += credits;
        }

        sb.append(line);
        sb.append("Total credits : ").append(totalCredits).append("\n");
        double gpa = enrollmentDAO.calculateGPA(s.getId());
        sb.append("GPA           : ").append(gpa < 0 ? "N/A" : String.format("%.2f / 4.5", gpa)).append("\n");

        JTextArea area = new JTextArea(sb.toString());
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setEditable(false);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(560, 360));
        JOptionPane.showMessageDialog(this, scroll, "Transcript - " + s.getName(), JOptionPane.PLAIN_MESSAGE);
    }

    // ----- Export CSV: save the transcript as a file that opens in Excel -----
    private void exportCsv() {
        Student s = (Student) studentBox.getSelectedItem();
        if (s == null) {
            JOptionPane.showMessageDialog(this, "Select a student first.");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("transcript_" + s.getStudentNo() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getPath() + ".csv");
        }

        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.print('\uFEFF'); // lets Excel read Korean/UTF-8 text correctly
            out.println("Student No," + csv(s.getStudentNo()));
            out.println("Name," + csv(s.getName()));
            out.println("Major," + csv(s.getMajor()));
            out.println();
            out.println("Code,Title,Credits,Grade");
            for (Object[] r : enrollmentDAO.getByStudent(s.getId())) {
                out.println(csv((String) r[1]) + "," + csv((String) r[2]) + "," + r[3] + "," + csv((String) r[4]));
            }
            out.println();
            double gpa = enrollmentDAO.calculateGPA(s.getId());
            out.println("GPA," + (gpa < 0 ? "N/A" : String.format("%.2f", gpa)));

            JOptionPane.showMessageDialog(this, "Saved to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Could not save file.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Wraps a value in quotes if it contains a comma or quote (CSV rule)
    private String csv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}