package dao;

import db.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EnrollmentDAO {

    public boolean enroll(int studentId, int courseId) {
        String sql = "INSERT INTO enrollments (student_id, course_id) VALUES (?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Each row: {enrollmentId, code, title, credits, grade}
    public List<Object[]> getByStudent(int studentId) {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT e.id, c.code, c.title, c.credits, e.grade " +
                     "FROM enrollments e JOIN courses c ON e.course_id = c.id " +
                     "WHERE e.student_id = ? ORDER BY c.code";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                            rs.getInt("id"),
                            rs.getString("code"),
                            rs.getString("title"),
                            rs.getInt("credits"),
                            rs.getString("grade")
                    });
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return rows;
    }

    public boolean setGrade(int enrollmentId, String grade) {
        String sql = "UPDATE enrollments SET grade=? WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, grade);
            ps.setInt(2, enrollmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean delete(int enrollmentId) {
        String sql = "DELETE FROM enrollments WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, enrollmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // GPA on the 4.5 scale = SUM(credits x grade points) / SUM(credits)
    // Returns -1 if the student has no graded courses yet
    public double calculateGPA(int studentId) {
        String sql = "SELECT SUM(c.credits * CASE e.grade " +
                     "WHEN 'A+' THEN 4.5 WHEN 'A' THEN 4.0 " +
                     "WHEN 'B+' THEN 3.5 WHEN 'B' THEN 3.0 " +
                     "WHEN 'C+' THEN 2.5 WHEN 'C' THEN 2.0 " +
                     "WHEN 'D+' THEN 1.5 WHEN 'D' THEN 1.0 " +
                     "ELSE 0 END) / SUM(c.credits) AS gpa " +
                     "FROM enrollments e JOIN courses c ON e.course_id = c.id " +
                     "WHERE e.student_id = ? AND e.grade IS NOT NULL";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double gpa = rs.getDouble("gpa");
                    if (!rs.wasNull()) return gpa;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }
}