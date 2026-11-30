package ui;

import dao.StudentDAO;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.Student;

public class StudentPanel extends JPanel {
    private final StudentDAO dao = new StudentDAO();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Student No", "Name", "Email", "Major"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false; // table is read-only; edit using the form
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 0 ? Integer.class : String.class; // ID sorts as a number
        }
    };
    private final JTable table = new JTable(tableModel);

    private final JTextField studentNoField = new JTextField(15);
    private final JTextField nameField = new JTextField(15);
    private final JTextField emailField = new JTextField(15);
    private final JTextField majorField = new JTextField(15);
    private final JTextField searchField = new JTextField(15);

    private int selectedId = -1; // -1 = no student selected

    public StudentPanel() {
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
        formPanel.setBorder(BorderFactory.createTitledBorder("Student Details"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(formPanel, c, 0, "Student No:", studentNoField);
        addFormRow(formPanel, c, 1, "Name:", nameField);
        addFormRow(formPanel, c, 2, "Email:", emailField);
        addFormRow(formPanel, c, 3, "Major:", majorField);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        JButton addButton = new JButton("Add");
        JButton updateButton = new JButton("Update");
        JButton deleteButton = new JButton("Delete");
        JButton clearButton = new JButton("Clear");
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);

        c.gridx = 0; c.gridy = 4; c.gridwidth = 2;
        formPanel.add(buttonPanel, c);

        c.gridy = 5; c.weighty = 1; // push form to the top
        formPanel.add(Box.createVerticalGlue(), c);

        add(formPanel, BorderLayout.EAST);

        // ----- Actions -----
        addButton.addActionListener(e -> addStudent());
        updateButton.addActionListener(e -> updateStudent());
        deleteButton.addActionListener(e -> deleteStudent());
        clearButton.addActionListener(e -> clearForm());
        searchButton.addActionListener(e -> loadStudents(dao.search(searchField.getText().trim())));
        showAllButton.addActionListener(e -> {
            searchField.setText("");
            loadStudents(dao.getAll());
        });

        // Clicking a row fills the form
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) fillFormFromTable();
        });

        loadStudents(dao.getAll());
    }

    private void addFormRow(JPanel panel, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridwidth = 1;
        c.gridx = 0; c.gridy = row; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(field, c);
    }

    private void loadStudents(List<Student> students) {
        tableModel.setRowCount(0);
        for (Student s : students) {
            tableModel.addRow(new Object[]{
                    s.getId(), s.getStudentNo(), s.getName(), s.getEmail(), s.getMajor()
            });
        }
    }

    private void fillFormFromTable() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int row = table.convertRowIndexToModel(viewRow); // screen row -> real data row
        selectedId = (int) tableModel.getValueAt(row, 0);
        studentNoField.setText((String) tableModel.getValueAt(row, 1));
        nameField.setText((String) tableModel.getValueAt(row, 2));
        emailField.setText((String) tableModel.getValueAt(row, 3));
        majorField.setText((String) tableModel.getValueAt(row, 4));
    }

    // Reads the form; returns null if input is invalid
    private Student readForm() {
        String studentNo = studentNoField.getText().trim();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String major = majorField.getText().trim();

        if (studentNo.isEmpty() || name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Student No and Name are required.");
            return null;
        }
        if (!email.isEmpty() && !email.contains("@")) {
            JOptionPane.showMessageDialog(this, "Please enter a valid email.");
            return null;
        }
        return new Student(studentNo, name, email, major);
    }

    private void addStudent() {
        Student s = readForm();
        if (s == null) return;
        if (dao.add(s)) {
            JOptionPane.showMessageDialog(this, "Student added.");
            loadStudents(dao.getAll());
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Could not add student. The Student No may already exist.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStudent() {
        if (selectedId == -1) {
            JOptionPane.showMessageDialog(this, "Select a student from the table first.");
            return;
        }
        Student s = readForm();
        if (s == null) return;
        s.setId(selectedId);
        if (dao.update(s)) {
            JOptionPane.showMessageDialog(this, "Student updated.");
            loadStudents(dao.getAll());
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Could not update student.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteStudent() {
        if (selectedId == -1) {
            JOptionPane.showMessageDialog(this, "Select a student from the table first.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete this student? Their enrollments will also be removed.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        if (dao.delete(selectedId)) {
            JOptionPane.showMessageDialog(this, "Student deleted.");
            loadStudents(dao.getAll());
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Could not delete student.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        selectedId = -1;
        studentNoField.setText("");
        nameField.setText("");
        emailField.setText("");
        majorField.setText("");
        table.clearSelection();
    }
}