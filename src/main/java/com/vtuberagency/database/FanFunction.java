package com.vtuberagency.database;

import java.sql.*;

public class FanFunction {

    // Get a fan's own profile
    public static ResultSet getFanProfile(int fanId) {
        String sql = "SELECT u.username, f.display_name, f.bio, f.notifications_enabled, f.public_profile " +
                     "FROM fans f JOIN users u ON f.fan_id = u.user_id WHERE f.fan_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Follow a VTuber
    public static boolean followVTuber(int fanId, int vtuberId) {
        String sql = "INSERT INTO follows (fan_id, vtuber_id) VALUES (?, ?)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Unfollow a VTuber
    public static boolean unfollowVTuber(int fanId, int vtuberId) {
        String sql = "DELETE FROM follows WHERE fan_id = ? AND vtuber_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get all VTubers a fan follows
    public static ResultSet getFollowedVTubers(int fanId) {
        String sql = "SELECT v.stage_name, u.username, v.talent_status " +
                     "FROM follows f JOIN vtubers v ON f.vtuber_id = v.vtuber_id " +
                     "JOIN users u ON v.vtuber_id = u.user_id WHERE f.fan_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // View upcoming stream schedules of followed VTubers
    public static ResultSet getFollowedSchedules(int fanId) {
        String sql = "SELECT v.stage_name, s.title, s.scheduled_at, s.platform, s.status " +
                     "FROM stream_schedules s JOIN vtubers v ON s.vtuber_id = v.vtuber_id " +
                     "JOIN follows f ON v.vtuber_id = f.vtuber_id " +
                     "WHERE f.fan_id = ? AND s.status = 'UPCOMING' ORDER BY s.scheduled_at";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Vote in a poll
    public static boolean voteInPoll(int fanId, int pollId, int optionId) {
        String sql = "INSERT INTO poll_votes (fan_id, poll_id, option_id) VALUES (?, ?, ?)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            ps.setInt(2, pollId);
            ps.setInt(3, optionId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Check if a fan already voted in a poll
    public static boolean hasVoted(int fanId, int pollId) {
        String sql = "SELECT 1 FROM poll_votes WHERE fan_id = ? AND poll_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            ps.setInt(2, pollId);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // View active polls from followed VTubers
    public static ResultSet getActivePolls(int fanId) {
        String sql = "SELECT p.poll_id, v.stage_name, p.question, p.expires_at " +
                     "FROM polls p JOIN vtubers v ON p.vtuber_id = v.vtuber_id " +
                     "JOIN follows f ON v.vtuber_id = f.vtuber_id " +
                     "WHERE f.fan_id = ? AND p.is_active = TRUE ORDER BY p.created_at DESC";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}
