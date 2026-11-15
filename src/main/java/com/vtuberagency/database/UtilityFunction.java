package com.vtuberagency.database;

import java.sql.*;

public class UtilityFunction {

    // Get all users
    public static ResultSet getAllUsers() {
        String sql = "SELECT user_id, username, email, role, is_active, created_at " +
                     "FROM users ORDER BY role, username";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Deactivate a user account
    public static boolean deactivateUser(int userId) {
        String sql = "UPDATE users SET is_active = FALSE WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, userId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get follower count of a VTuber
    public static int getFollowerCount(int vtuberId) {
        String sql = "SELECT COUNT(*) AS follower_count FROM follows WHERE vtuber_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("follower_count");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // Search VTubers by stage name
    public static ResultSet searchVTubers(String keyword) {
        String sql = "SELECT v.stage_name, u.username, v.talent_status " +
                     "FROM vtubers v JOIN users u ON v.vtuber_id = u.user_id " +
                     "WHERE v.stage_name ILIKE ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, "%" + keyword + "%");
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}
