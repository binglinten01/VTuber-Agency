package com.vtuberagency.database;

import java.sql.*;

public class VTuberFunction {

    // Get a VTuber's own profile (includes follower_count and manager_id)
    public static ResultSet getVTuberProfile(int vtuberId) {
        String sql = "SELECT u.username, v.stage_name, v.talent_status, v.debut_date, v.follower_count, v.managed_by AS manager_id " +
                     "FROM vtubers v JOIN users u ON v.user_id = u.user_id " +
                     "WHERE v.user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Update stage name
    public static boolean updateStageName(int vtuberId, String stageName) {
        String sql = "UPDATE vtubers SET stage_name = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, stageName);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Update the editable VTuber profile fields.
    public static boolean updateVTuberProfile(int vtuberId, String stageName) {
        return updateStageName(vtuberId, stageName);
    }

    // Submit a content proposal
    public static boolean submitProposal(int vtuberId, String title, String description) {
        String sql = "INSERT INTO content_proposals (vtuber_id, title, description) VALUES (?, ?, ?)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            ps.setString(2, title);
            ps.setString(3, description);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get all content proposals submitted by a VTuber
    public static ResultSet getProposalsByVTuber(int vtuberId) {
        String sql = "SELECT proposal_id, title, description, status, manager_note, reviewed_by, submitted_at, reviewed_at " +
                     "FROM content_proposals WHERE vtuber_id = ? ORDER BY submitted_at DESC";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Get all stream schedules for a VTuber by stage name
    public static ResultSet getSchedulesByVTuber(String stageName) {
        String sql = "SELECT s.schedule_id, s.vtuber_id, v.stage_name, s.title, s.scheduled_at, s.platform " +
                     "FROM stream_schedules s " +
                     "JOIN vtubers v ON s.vtuber_id = v.user_id " +
                     "WHERE v.stage_name = ? ORDER BY s.scheduled_at";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, stageName);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Add a stream schedule
    public static boolean addSchedule(int vtuberId, String title, Timestamp scheduledAt, String platform) {
        String sql = "INSERT INTO stream_schedules (vtuber_id, title, scheduled_at, platform) VALUES (?, ?, ?, ?)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            ps.setString(2, title);
            ps.setTimestamp(3, scheduledAt);
            ps.setString(4, platform);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}
