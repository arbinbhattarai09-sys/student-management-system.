package ui;

import dao.StatsDAO;

import javax.swing.*;
import java.awt.*;

public class DashboardPanel extends JPanel {
    private final StatsDAO stats = new StatsDAO();

    private final JLabel studentsValue = new JLabel("-");
    private final JLabel coursesValue = new JLabel("-");
    private final JLabel enrollmentsValue = new JLabel("-");
    private final JLabel gpaValue = new JLabel("-");

    private final BarChartPanel gradeChart = new BarChartPanel("Grade distribution", "Grades given");
    private final BarChartPanel courseChart = new BarChartPanel("Enrollments per course", "Students enrolled");

    public DashboardPanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // ----- Top: a row of number tiles -----
        JPanel tiles = new JPanel(new GridLayout(1, 4, 12, 0));
        tiles.setOpaque(false);
        tiles.add(statTile("Students", studentsValue));
        tiles.add(statTile("Courses", coursesValue));
        tiles.add(statTile("Enrollments", enrollmentsValue));
        tiles.add(statTile("Average GPA (out of 4.5)", gpaValue));
        add(tiles, BorderLayout.NORTH);

        // ----- Center: two charts side by side -----
        JPanel charts = new JPanel(new GridLayout(1, 2, 12, 0));
        charts.setOpaque(false);
        charts.add(gradeChart);
        charts.add(courseChart);
        add(charts, BorderLayout.CENTER);

        refresh();
    }

    // Reloads every number and chart from the database
    public void refresh() {
        studentsValue.setText(String.valueOf(stats.countStudents()));
        coursesValue.setText(String.valueOf(stats.countCourses()));
        enrollmentsValue.setText(String.valueOf(stats.countEnrollments()));
        double gpa = stats.averageGPA();
        gpaValue.setText(gpa < 0 ? "-" : String.format("%.2f", gpa));

        gradeChart.setData(stats.gradeDistribution());
        courseChart.setData(stats.enrollmentsPerCourse());
    }

    // One tile: a small label on top, a big number below
    private JPanel statTile(String label, JLabel value) {
        int m = BarChartPanel.mode();
        JPanel tile = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BarChartPanel.SURFACE[m]);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(BarChartPanel.BORDER[m]);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        tile.setOpaque(false);
        tile.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel name = new JLabel(label);
        name.setFont(name.getFont().deriveFont(13f));
        name.setForeground(BarChartPanel.SECONDARY[m]);

        value.setFont(value.getFont().deriveFont(Font.BOLD, 26f));
        value.setForeground(BarChartPanel.INK[m]);

        tile.add(name, BorderLayout.NORTH);
        tile.add(value, BorderLayout.CENTER);
        return tile;
    }
}