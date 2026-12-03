package com.vtuberagency.database;

import java.sql.*;

public class FanFunction {

    public static ResultSet getFanProfile(int fanId) {
        String sql = "SELECT u.username, f.display_name, f.bio " +
                     "FROM fans f JOIN users u ON f.user_id = u.user_id WHERE f.user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Update a fan's profile
    public static boolean updateFanProfile(int fanId, String displayName, String bio) {
        String sql = "UPDATE fans SET display_name = ?, bio = ? WHERE user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setString(1, displayName);
            ps.setString(2, bio);
            ps.setInt(3, fanId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Follow a VTuber (transactional)
    public static boolean followVTuber(int fanId, int vtuberId) {
        String sql = "INSERT INTO follows (fan_id, vtuber_id) VALUES (?, ?)";
        String updateCountSql = "UPDATE vtubers SET follower_count = COALESCE(follower_count, 0) + 1 WHERE user_id = ?";
        return executeFollowTransaction(sql, updateCountSql, fanId, vtuberId, true);
    }

    // Unfollow a VTuber (transactional)
    public static boolean unfollowVTuber(int fanId, int vtuberId) {
        String sql = "DELETE FROM follows WHERE fan_id = ? AND vtuber_id = ?";
        String updateCountSql = "UPDATE vtubers SET follower_count = GREATEST(0, COALESCE(follower_count, 0) - 1) WHERE user_id = ?";
        return executeFollowTransaction(sql, updateCountSql, fanId, vtuberId, false);
    }

    // Executes a follow/unfollow mutation and follower_count update in a single transaction
    private static boolean executeFollowTransaction(String followSql, String countSql, int fanId, int vtuberId, boolean requireAffectedRow) {
        Connection conn = null;
        try {
            conn = connect.getConnection();
            conn.setAutoCommit(false);

            int rows;
            try (PreparedStatement ps = conn.prepareStatement(followSql)) {
                ps.setInt(1, fanId);
                ps.setInt(2, vtuberId);
                rows = ps.executeUpdate();
            }

            if (rows > 0) {
                try (PreparedStatement psCount = conn.prepareStatement(countSql)) {
                    psCount.setInt(1, vtuberId);
                    psCount.executeUpdate();
                }
            } else if (requireAffectedRow) {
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

    // Get all VTubers a fan follows
    public static ResultSet getFollowedVTubers(int fanId) {
        String sql = "SELECT v.user_id, v.stage_name, u.username, v.bio, v.talent_status, v.debut_date, v.managed_by, v.follower_count " +
                     "FROM follows f JOIN vtubers v ON f.vtuber_id = v.user_id " +
                     "JOIN users u ON v.user_id = u.user_id WHERE f.fan_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // View stream schedules of followed VTubers
    public static ResultSet getFollowedSchedules(int fanId) {
        String sql = "SELECT v.stage_name, s.title, s.scheduled_at, s.platform " +
                     "FROM stream_schedules s JOIN vtubers v ON s.vtuber_id = v.user_id " +
                     "JOIN follows f ON v.user_id = f.vtuber_id " +
                     "WHERE f.fan_id = ? ORDER BY s.scheduled_at";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Vote in a poll (rejects inactive/expired polls and mismatched options)
    public static boolean voteInPoll(int fanId, int pollId, int optionId) {
        String sql = "INSERT INTO poll_votes (fan_id, poll_id, option_id) " +
                     "SELECT ?, p.poll_id, po.option_id " +
                     "FROM polls p " +
                     "JOIN poll_options po ON po.poll_id = p.poll_id " +
                     "WHERE p.poll_id = ? AND po.option_id = ? " +
                     "AND p.is_active = TRUE " +
                     "AND (p.expires_at IS NULL OR p.expires_at > CURRENT_TIMESTAMP)";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            ps.setInt(2, pollId);
            ps.setInt(3, optionId);
            int rows = ps.executeUpdate();
            return rows > 0;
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

    // View active, non-expired polls from followed VTubers
    public static ResultSet getActivePolls(int fanId) {
        String sql = "SELECT p.poll_id, v.stage_name, p.question, p.expires_at " +
                     "FROM polls p JOIN vtubers v ON p.vtuber_id = v.user_id " +
                     "JOIN follows f ON v.user_id = f.vtuber_id " +
                     "WHERE f.fan_id = ? AND p.is_active = TRUE " +
                     "AND (p.expires_at IS NULL OR p.expires_at > CURRENT_TIMESTAMP) " +
                     "ORDER BY p.created_at DESC";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, fanId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Get all options for a specific poll (option_id and option_text)
    public static ResultSet getPollOptions(int pollId) {
        String sql = "SELECT option_id, option_text FROM poll_options WHERE poll_id = ? ORDER BY option_id";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, pollId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}
