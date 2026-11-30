package ui;

import dao.CourseDAO;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.Course;

public class CoursePanel extends JPanel {
    private final CourseDAO dao = new CourseDAO();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Code", "Title", "Credits"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int column) {
            // ID and Credits sort as numbers, the rest as text
            return (column == 0 || column == 3) ? Integer.class : String.class;
        }
    };
    private final JTable table = new JTable(tableModel);

    private final JTextField codeField = new JTextField(15);
    private final JTextField titleField = new JTextField(15);
    private final JTextField creditsField = new JTextField(15);
    private final JTextField searchField = new JTextField(15);

    private int selectedId = -1;

    public CoursePanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // ----- Top: search bar -----
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton searchButton = new JButton("Search");
        JButton showAllButton = new JButton("Show All");
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(showAllButton);
        add(searchPanel, BorderLayout.NORTH);

        // ----- Center: table -----
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true); // click a column header to sort
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ----- Right: form -----
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Course Details"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(formPanel, c, 0, "Code:", codeField);
        addFormRow(formPanel, c, 1, "Title:", titleField);
        addFormRow(formPanel, c, 2, "Credits:", creditsField);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        JButton addButton = new JButton("Add");
        JButton updateButton = new JButton("Update");
        JButton deleteButton = new JButton("Delete");
        JButton clearButton = new JButton("Clear");
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        formPanel.add(buttonPanel, c);

        c.gridy = 4; c.weighty = 1;
        formPanel.add(Box.createVerticalGlue(), c);

        add(formPanel, BorderLayout.EAST);

        // ----- Actions -----
        addButton.addActionListener(e -> addCourse());
        updateButton.addActionListener(e -> updateCourse());
        deleteButton.addActionListener(e -> deleteCourse());
        clearButton.addActionListener(e -> clearForm());
        searchButton.addActionListener(e -> loadCourses(dao.search(searchField.getText().trim())));
        showAllButton.addActionListener(e -> {
            searchField.setText("");
            loadCourses(dao.getAll());
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) fillFormFromTable();
        });

        loadCourses(dao.getAll());
    }

    private void addFormRow(JPanel panel, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridwidth = 1;
        c.gridx = 0; c.gridy = row; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(field, c);
    }

    private void loadCourses(List<Course> courses) {
        tableModel.setRowCount(0);
        for (Course co : courses) {
            tableModel.addRow(new Object[]{co.getId(), co.getCode(), co.getTitle(), co.getCredits()});
        }
    }

    private void fillFormFromTable() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int row = table.convertRowIndexToModel(viewRow); // screen row -> real data row
        selectedId = (int) tableModel.getValueAt(row, 0);
        codeField.setText((String) tableModel.getValueAt(row, 1));
        titleField.setText((String) tableModel.getValueAt(row, 2));
        creditsField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
    }

    // Reads the form; returns null if input is invalid
    private Course readForm() {
        String code = codeField.getText().trim();
        String title = titleField.getText().trim();
        String creditsText = creditsField.getText().trim();

        if (code.isEmpty() || title.isEmpty() || creditsText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Code, Title and Credits are required.");
            return null;
        }
        int credits;
        try {
            credits = Integer.parseInt(creditsText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Credits must be a whole number.");
            return null;
        }
        if (credits < 1 || credits > 6) {
            JOptionPane.showMessageDialog(this, "Credits must be between 1 and 6.");
            return null;
        }
        return new Course(code, title, credits);
    }

    private void addCourse() {
        Course co = readForm();
        if (co == null) return;
        if (dao.add(co)) {
            JOptionPane.showMessageDialog(this, "Course added.");
            loadCourses(dao.getAll());
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Could not add course. The Code may already exist.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateCourse() {
        if (selectedId == -1) {
            JOptionPane.showMessageDialog(this, "Select a course from the table first.");
            return;
        }
        Course co = readForm();
        if (co == null) return;
        co.setId(selectedId);
        if (dao.update(co)) {
            JOptionPane.showMessageDialog(this, "Course updated.");
            loadCourses(dao.getAll());
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Could not update course.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteCourse() {
        if (selectedId == -1) {
            JOptionPane.showMessageDialog(this, "Select a course from the table first.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete this course? All enrollments in it will also be removed.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        if (dao.delete(selectedId)) {
            JOptionPane.showMessageDialog(this, "Course deleted.");
            loadCourses(dao.getAll());
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Could not delete course.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        selectedId = -1;
        codeField.setText("");
        titleField.setText("");
        creditsField.setText("");
        table.clearSelection();
    }
}