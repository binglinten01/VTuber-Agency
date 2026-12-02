package com.vtuberagency.database;

import java.sql.*;

public class UserFunction {

    // Register a new user and create the matching role row (managers, vtubers, or fans)
    public static boolean registerUser(String username, String passwordHash, String role) {
        String normalizedRole = role == null ? "" : role.trim().toUpperCase();
        String insertUserSql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?) RETURNING user_id";
        Connection conn = null;
        try {
            conn = connect.getConnection();
            conn.setAutoCommit(false);

            int newUserId;
            try (PreparedStatement psUser = conn.prepareStatement(insertUserSql)) {
                psUser.setString(1, username);
                psUser.setString(2, passwordHash);
                psUser.setString(3, normalizedRole);
                ResultSet rs = psUser.executeQuery();
                if (!rs.next()) {
                    conn.rollback();
                    return false;
                }
                newUserId = rs.getInt("user_id");
            }

            switch (normalizedRole) {
                case "MANAGER":
                    try (PreparedStatement psRole = conn.prepareStatement(
                            "INSERT INTO managers (user_id, hire_date) VALUES (?, CURRENT_DATE)")) {
                        psRole.setInt(1, newUserId);
                        psRole.executeUpdate();
                    }
                    break;
                case "VTUBER":
                    try (PreparedStatement psRole = conn.prepareStatement(
                            "INSERT INTO vtubers (user_id, stage_name, debut_date) VALUES (?, ?, CURRENT_DATE)")) {
                        psRole.setInt(1, newUserId);
                        psRole.setString(2, username);
                        psRole.executeUpdate();
                    }
                    break;
                case "FAN":
                    try (PreparedStatement psRole = conn.prepareStatement(
                            "INSERT INTO fans (user_id, display_name) VALUES (?, ?)")) {
                        psRole.setInt(1, newUserId);
                        psRole.setString(2, username);
                        psRole.executeUpdate();
                    }
                    break;
                default:
                    conn.rollback();
                    return false;
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    // Login — returns ResultSet with user_id, username, password_hash, role
    public static ResultSet loginUser(String username) {
        String sql = "SELECT user_id, username, password_hash, role FROM users WHERE username = ? AND is_active = TRUE";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, username);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Update username (applies to any user/role)
    public static boolean updateUsername(int userId, String newUsername) {
        String sql = "UPDATE users SET username = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, newUsername);
            ps.setInt(2, userId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Update password (applies to any user/role)
    public static boolean updatePassword(int userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
