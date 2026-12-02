package com.vtuberagency.database;

import java.sql.*;

public class UtilityFunction {

    // Get all users
    public static ResultSet getAllUsers() {
        String sql = "SELECT user_id, username, role, is_active, created_at " +
                     "FROM users ORDER BY role, username";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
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

    // Search VTubers by stage name (includes user_id and follower_count)
    public static ResultSet searchVTubers(String keyword) {
        String sql = "SELECT v.user_id, v.stage_name, u.username, v.talent_status, v.follower_count " +
                     "FROM vtubers v JOIN users u ON v.user_id = u.user_id " +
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

    // Get all VTubers (for fan discovery or manager assignment)
    public static ResultSet getAllVTubers() {
        String sql = "SELECT v.user_id, v.stage_name, u.username, v.bio, v.talent_status, v.debut_date, v.follower_count, v.managed_by " +
                     "FROM vtubers v JOIN users u ON v.user_id = u.user_id " +
                     "ORDER BY v.stage_name";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}
