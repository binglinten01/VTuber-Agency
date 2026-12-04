package com.vtuberagency.database;

import java.sql.*;

public class VTuberFunction {

    // Get a VTuber's own profile (includes follower_count and manager_id)
    public static ResultSet getVTuberProfile(int vtuberId) {
        String sql = "SELECT u.username, v.stage_name, v.bio, v.talent_status, v.debut_date, v.follower_count, v.managed_by AS manager_id " +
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

    // Get the manager ID assigned to a VTuber (-1 if none)
    public static int getManagerId(int vtuberId) {
        String sql = "SELECT managed_by FROM vtubers WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int managerId = rs.getInt("managed_by");
                if (!rs.wasNull()) return managerId;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    // Set/update the manager ID for a VTuber and sync manager talent counts
    public static boolean setManagerId(int vtuberId, int managerId) {
        return ManagerFunction.assignVTuber(vtuberId, managerId);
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

    // Update bio
    public static boolean updateBio(int vtuberId, String bio) {
        String sql = "UPDATE vtubers SET bio = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, bio);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Update VTuber profile (stage name and bio together)
    public static boolean updateVTuberProfile(int vtuberId, String stageName, String bio) {
        String sql = "UPDATE vtubers SET stage_name = ?, bio = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, stageName);
            ps.setString(2, bio);
            ps.setInt(3, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Change talent status
    public static boolean changeTalentStatus(int vtuberId, String status) {
        String sql = "UPDATE vtubers SET talent_status = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, status);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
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
        String sql = "SELECT s.schedule_id, v.stage_name, s.title, s.scheduled_at, s.platform " +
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

    // Update a stream schedule
    public static boolean updateSchedule(int scheduleId, int vtuberId, Timestamp scheduledAt) {
        String sql = "UPDATE stream_schedules SET scheduled_at = ? " +
                     "WHERE schedule_id = ? AND vtuber_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setTimestamp(1, scheduledAt);
            ps.setInt(2, scheduleId);
            ps.setInt(3, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Cancel (delete) a stream schedule
    public static boolean cancelSchedule(int scheduleId, int vtuberId) {
        String sql = "DELETE FROM stream_schedules " +
                     "WHERE schedule_id = ? AND vtuber_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, scheduleId);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Create a poll — returns the new poll_id, or -1 on failure
    public static int createPoll(int vtuberId, String question, Timestamp expiresAt) {
        String sql = "INSERT INTO polls (vtuber_id, question, expires_at) VALUES (?, ?, ?) RETURNING poll_id";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            ps.setString(2, question);
            ps.setTimestamp(3, expiresAt);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("poll_id");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    // Add a poll option
    public static boolean addPollOption(int pollId, String optionText) {
        String sql = "INSERT INTO poll_options (poll_id, option_text) VALUES (?, ?)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, pollId);
            ps.setString(2, optionText);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get poll results
    public static ResultSet getPollResults(int pollId) {
        String sql = "SELECT po.option_text, COUNT(pv.fan_id) AS votes " +
                     "FROM poll_options po LEFT JOIN poll_votes pv ON po.option_id = pv.option_id " +
                     "WHERE po.poll_id = ? GROUP BY po.option_text ORDER BY votes DESC";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, pollId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Get all polls created by a VTuber
    public static ResultSet getPollsByVTuber(int vtuberId) {
        String sql = "SELECT p.poll_id, v.stage_name, p.question, p.created_at, p.expires_at, p.is_active " +
                     "FROM polls p JOIN vtubers v ON p.vtuber_id = v.user_id " +
                     "WHERE p.vtuber_id = ? ORDER BY p.created_at DESC";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, vtuberId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Close/deactivate a poll
    public static boolean closePoll(int pollId, int vtuberId) {
        String sql = "UPDATE polls SET is_active = FALSE WHERE poll_id = ? AND vtuber_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, pollId);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
