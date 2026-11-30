package dao;

import db.DBConnection;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

// Numbers for the Dashboard tab
public class StatsDAO {
    private static final String[] GRADES = {"A+", "A", "B+", "B", "C+", "C", "D+", "D", "F"};

    // Grade points on the 4.5 scale (same rule as EnrollmentDAO)
    private static final String GRADE_POINTS =
            "CASE e.grade WHEN 'A+' THEN 4.5 WHEN 'A' THEN 4.0 " +
            "WHEN 'B+' THEN 3.5 WHEN 'B' THEN 3.0 " +
            "WHEN 'C+' THEN 2.5 WHEN 'C' THEN 2.0 " +
            "WHEN 'D+' THEN 1.5 WHEN 'D' THEN 1.0 ELSE 0 END";

    public int countStudents() {
        return countRows("SELECT COUNT(*) FROM students");
    }

    public int countCourses() {
        return countRows("SELECT COUNT(*) FROM courses");
    }

    public int countEnrollments() {
        return countRows("SELECT COUNT(*) FROM enrollments");
    }

    private int countRows(String sql) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // The average of every student's GPA (students with at least one grade); -1 if none yet
    public double averageGPA() {
        String sql = "SELECT AVG(gpa) FROM (" +
                     "SELECT SUM(c.credits * " + GRADE_POINTS + ") / SUM(c.credits) AS gpa " +
                     "FROM enrollments e JOIN courses c ON e.course_id = c.id " +
                     "WHERE e.grade IS NOT NULL GROUP BY e.student_id) AS per_student";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                double avg = rs.getDouble(1);
                if (!rs.wasNull()) return avg;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    // How many times each grade was given, in order A+ ... F (grades never given count as 0)
    public Map<String, Integer> gradeDistribution() {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String g : GRADES) result.put(g, 0);

        String sql = "SELECT grade, COUNT(*) FROM enrollments WHERE grade IS NOT NULL GROUP BY grade";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String grade = rs.getString(1);
                if (result.containsKey(grade)) result.put(grade, rs.getInt(2));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    // How many students are enrolled in each course, most popular first
    public Map<String, Integer> enrollmentsPerCourse() {
        Map<String, Integer> result = new LinkedHashMap<>();
        String sql = "SELECT c.code, COUNT(e.id) FROM courses c " +
                     "LEFT JOIN enrollments e ON e.course_id = c.id " +
                     "GROUP BY c.id, c.code ORDER BY COUNT(e.id) DESC, c.code";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString(1), rs.getInt(2));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }
}
