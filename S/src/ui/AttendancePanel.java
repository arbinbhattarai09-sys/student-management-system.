package ui;

import dao.AttendanceDAO;
import dao.CourseDAO;
import model.Course;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AttendancePanel extends JPanel {

    private static final String[] STATUSES = {"Present", "Late", "Absent"};
    private static final Color GREEN = new Color(0x1D9E75);
    private static final Color ORANGE = new Color(0xC27803);
    private static final Color RED = new Color(0xD92D20);

    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final CourseDAO courseDAO = new CourseDAO();

    private final JComboBox<Course> courseBox = new JComboBox<>();
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JLabel noteLabel = new JLabel(" ");
    private final JLabel summaryLabel = new JLabel(" ");

    // Column 0 (enrollment id) is kept in the model but hidden from the table
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Enrollment", "Student No", "Name", "Status", "Attendance so far"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 3; // only Status can be changed
        }
    };
    private final JTable table = new JTable(model);

    private boolean loading = false; // stops reloading while the course list is being filled

    public AttendancePanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // ----- Top: course and date -----
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        JButton todayButton = new JButton("Today");
        todayButton.addActionListener(e -> dateSpinner.setValue(new java.util.Date()));

        courseBox.addActionListener(e -> loadSheet());
        dateSpinner.addChangeListener(e -> loadSheet());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(new JLabel("Course:"));
        top.add(courseBox);
        top.add(Box.createHorizontalStrut(12));
        top.add(new JLabel("Date:"));
        top.add(dateSpinner);
        top.add(todayButton);
        top.add(Box.createHorizontalStrut(12));
        top.add(noteLabel);
        add(top, BorderLayout.NORTH);

        // ----- Center: the attendance sheet -----
        table.setRowHeight(26);
        table.getTableHeader().setReorderingAllowed(false);
        table.removeColumn(table.getColumnModel().getColumn(0)); // hide the enrollment id
        table.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(new JComboBox<>(STATUSES)));
        table.getColumnModel().getColumn(2).setCellRenderer(new StatusRenderer());
        model.addTableModelListener(e -> updateSummary());
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ----- Bottom: counts + buttons -----
        JButton allPresentButton = new JButton("All present");
        allPresentButton.addActionListener(e -> markAll("Present"));
        JButton saveButton = new JButton("Save attendance");
        saveButton.addActionListener(e -> saveSheet());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(allPresentButton);
        buttons.add(saveButton);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(summaryLabel, BorderLayout.WEST);
        bottom.add(buttons, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        reload();
    }

    // Called when the tab is opened: reloads the course list, then the sheet
    public void reload() {
        Course selected = (Course) courseBox.getSelectedItem();
        loading = true;
        courseBox.removeAllItems();
        for (Course c : courseDAO.getAll()) {
            courseBox.addItem(c);
            if (selected != null && c.getId() == selected.getId()) {
                courseBox.setSelectedItem(c); // keep the same course selected
            }
        }
        loading = false;
        loadSheet();
    }

    private LocalDate selectedDate() {
        java.util.Date d = (java.util.Date) dateSpinner.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // Shows every student in the chosen course, with their status on the chosen date
    private void loadSheet() {
        if (loading) {
            return;
        }
        if (table.isEditing()) {
            table.getCellEditor().cancelCellEditing();
        }
        model.setRowCount(0);

        Course course = (Course) courseBox.getSelectedItem();
        if (course == null) {
            noteLabel.setText("Add a course first.");
            return;
        }
        try {
            List<AttendanceDAO.Row> rows = attendanceDAO.getSheet(course.getId(), selectedDate());
            boolean taken = false;
            for (AttendanceDAO.Row r : rows) {
                if (r.status() != null) {
                    taken = true;
                }
                String status = (r.status() == null) ? "Present" : toLabel(r.status());
                String percent = (r.percent() < 0) ? "-" : r.percent() + "%";
                model.addRow(new Object[]{r.enrollmentId(), r.studentNo(), r.name(), status, percent});
            }
            if (rows.isEmpty()) {
                noteLabel.setText("No students are enrolled in this course.");
            } else if (taken) {
                noteLabel.setText("Saved for this date. You can change it and save again.");
            } else {
                noteLabel.setText("Not taken yet for this date. Everyone starts as Present.");
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            noteLabel.setText("Can't load attendance. Is MySQL running?");
        }
        updateSummary();
    }

    private void markAll(String status) {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        for (int row = 0; row < model.getRowCount(); row++) {
            model.setValueAt(status, row, 3);
        }
    }

    private void saveSheet() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing(); // keep the last change
        }
        Course course = (Course) courseBox.getSelectedItem();
        if (course == null || model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "There are no students to save.");
            return;
        }

        Map<Integer, String> statuses = new LinkedHashMap<>();
        for (int row = 0; row < model.getRowCount(); row++) {
            int enrollmentId = (Integer) model.getValueAt(row, 0);
            String status = ((String) model.getValueAt(row, 3)).toUpperCase(); // PRESENT, LATE, ABSENT
            statuses.put(enrollmentId, status);
        }

        try {
            attendanceDAO.saveSheet(selectedDate(), statuses);
            loadSheet(); // shows the new percentages
            JOptionPane.showMessageDialog(this, "Attendance saved for " + course.getCode() + " on " + selectedDate() + ".");
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Nothing was saved, because:\n" + ex.getMessage(),
                    "Save attendance", JOptionPane.ERROR_MESSAGE);
        }
    }

    // "Present 3  ·  Late 1  ·  Absent 0" under the table
    private void updateSummary() {
        int present = 0, late = 0, absent = 0;
        for (int row = 0; row < model.getRowCount(); row++) {
            switch ((String) model.getValueAt(row, 3)) {
                case "Present" -> present++;
                case "Late" -> late++;
                default -> absent++;
            }
        }
        summaryLabel.setText("Present " + present + "   ·   Late " + late + "   ·   Absent " + absent);
    }

    // PRESENT -> Present
    private static String toLabel(String status) {
        return status.charAt(0) + status.substring(1).toLowerCase();
    }

    // Colors the Status column: green, orange or red
    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                switch (String.valueOf(value)) {
                    case "Present" -> c.setForeground(GREEN);
                    case "Late" -> c.setForeground(ORANGE);
                    default -> c.setForeground(RED);
                }
            }
            setFont(getFont().deriveFont(Font.BOLD));
            return c;
        }
    }
}
