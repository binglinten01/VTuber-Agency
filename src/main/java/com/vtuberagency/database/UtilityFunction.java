package com.vtuberagency.database;

import java.sql.*;

public class UtilityFunction {

    // Get all VTubers (for fan discovery or manager assignment)
    public static ResultSet getAllVTubers() {
        String sql = "SELECT v.user_id, v.stage_name, u.username, v.talent_status, v.debut_date, v.follower_count, v.managed_by " +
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
