package dao;

import db.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AttendanceDAO {

    // One line of the attendance sheet: a student who is enrolled in the course.
    // status is null if attendance wasn't taken on that date yet.
    // percent is the attendance so far in this course, or -1 if it was never taken.
    public record Row(int enrollmentId, String studentNo, String name, String status, int percent) {}

    // Attendance % = (present + late) / all classes so far
    private static final String PERCENT =
            "(SELECT ROUND(100 * SUM(a2.status <> 'ABSENT') / COUNT(*)) "
            + "FROM attendance a2 WHERE a2.enrollment_id = e.id)";

    // Every student in a course, with their status on the given date
    public List<Row> getSheet(int courseId, LocalDate date) throws SQLException {
        String sql = "SELECT e.id, s.student_no, s.name, a.status, " + PERCENT + " AS percent "
                + "FROM enrollments e "
                + "JOIN students s ON s.id = e.student_id "
                + "LEFT JOIN attendance a ON a.enrollment_id = e.id AND a.class_date = ? "
                + "WHERE e.course_id = ? "
                + "ORDER BY s.student_no";
        List<Row> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.setInt(2, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int percent = rs.getInt("percent");
                    if (rs.wasNull()) {
                        percent = -1; // never taken
                    }
                    rows.add(new Row(rs.getInt("id"), rs.getString("student_no"),
                            rs.getString("name"), rs.getString("status"), percent));
                }
            }
        }
        return rows;
    }

    // Saves the whole sheet for one date in ONE transaction: all of it, or nothing.
    // statuses maps enrollment id -> PRESENT, LATE or ABSENT
    public void saveSheet(LocalDate date, Map<Integer, String> statuses) throws SQLException {
        String delete = "DELETE FROM attendance WHERE enrollment_id = ? AND class_date = ?";
        String insert = "INSERT INTO attendance (enrollment_id, class_date, status) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false); // start the transaction
            try (PreparedStatement del = con.prepareStatement(delete);
                 PreparedStatement ins = con.prepareStatement(insert)) {
                for (Map.Entry<Integer, String> entry : statuses.entrySet()) {
                    del.setInt(1, entry.getKey());
                    del.setDate(2, Date.valueOf(date));
                    del.addBatch();

                    ins.setInt(1, entry.getKey());
                    ins.setDate(2, Date.valueOf(date));
                    ins.setString(3, entry.getValue());
                    ins.addBatch();
                }
                del.executeBatch(); // remove anything saved before for this date
                ins.executeBatch(); // save the new statuses
                con.commit();
            } catch (SQLException e) {
                con.rollback(); // something failed: undo everything
                throw e;
            }
        }
    }

    // For the student portal: attendance % for each of a student's enrollments
    public Map<Integer, Integer> getPercentByEnrollment(int studentId) {
        String sql = "SELECT e.id, " + PERCENT + " AS percent FROM enrollments e WHERE e.student_id = ?";
        Map<Integer, Integer> result = new HashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int percent = rs.getInt("percent");
                    if (!rs.wasNull()) {
                        result.put(rs.getInt("id"), percent);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }
}
