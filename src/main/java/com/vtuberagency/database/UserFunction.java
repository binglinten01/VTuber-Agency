package com.vtuberagency.database;

import java.sql.*;

public class UserFunction {

    // Register a new user
    public static boolean registerUser(String username, String email, String passwordHash, String role) {
        String sql = "INSERT INTO users (username, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, role);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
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
}
