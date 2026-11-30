package dao;

import db.DBConnection;
import util.PasswordUtil;

import java.sql.*;

public class UserDAO {

    // Returns the role ("ADMIN", "TEACHER" or "STUDENT") if the login is correct, otherwise null.
    // Throws SQLException if the database cannot be reached (so the login screen can say so).
    public String login(String username, String password) throws SQLException {
        String sql = "SELECT id, password, role FROM users WHERE username=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);

            int id;
            String stored;
            String role;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null; // no such user
                id = rs.getInt("id");
                stored = rs.getString("password");
                role = rs.getString("role");
            }

            if (PasswordUtil.isHashed(stored)) {
                return PasswordUtil.verify(password, stored) ? role : null;
            }

            // Older account still stored as plain text: check it, then upgrade it to a hash
            if (stored != null && stored.equals(password)) {
                updatePassword(con, id, PasswordUtil.hash(password));
                return role;
            }
            return null;
        }
    }

    // Changes the password if the current one is correct; the new one is stored as a hash
    public boolean changePassword(String username, String currentPassword, String newPassword) {
        try {
            if (login(username, currentPassword) == null) return false;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
        String sql = "UPDATE users SET password=? WHERE username=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(newPassword));
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void updatePassword(Connection con, int userId, String hashed) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET password=? WHERE id=?")) {
            ps.setString(1, hashed);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    // For STUDENT accounts: returns the linked student's id, or -1 if not linked
    public int getStudentId(String username) {
        String sql = "SELECT student_id FROM users WHERE username=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt("student_id");
                    if (!rs.wasNull()) return id;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }
}
