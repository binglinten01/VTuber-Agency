package com.vtuberagency.database;

import java.sql.*;

public class ManagerFunction {

    // Get a manager's own profile
    public static ResultSet getManagerProfile(int managerId) {
        String sql = "SELECT u.username, m.hire_date, m.salary, m.number_of_talents " +
                     "FROM managers m JOIN users u ON m.user_id = u.user_id " +
                     "WHERE m.user_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Get all VTubers managed by a manager
    public static ResultSet getVTubersByManager(int managerId) {
        String sql = "SELECT v.user_id, u.username, v.stage_name, v.bio, v.talent_status, v.debut_date, v.follower_count " +
                     "FROM vtubers v JOIN users u ON v.user_id = u.user_id " +
                     "WHERE v.managed_by = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Assign a VTuber to a manager and sync manager talent counts
    public static boolean assignVTuber(int vtuberId, int managerId) {
        String sql = "UPDATE vtubers SET managed_by = ? WHERE user_id = ?";
        String syncCountSql = "UPDATE managers m SET number_of_talents = " +
                              "(SELECT COUNT(*) FROM vtubers v WHERE v.managed_by = m.user_id)";
        try {
            Connection conn = connect.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, managerId);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();

            PreparedStatement psSync = conn.prepareStatement(syncCountSql);
            psSync.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get all pending content proposals
    public static ResultSet getPendingProposals() {
        String sql = "SELECT cp.proposal_id, u.username, cp.title, cp.description, cp.manager_note, cp.submitted_at " +
                     "FROM content_proposals cp JOIN users u ON cp.vtuber_id = u.user_id " +
                     "WHERE cp.status = 'PENDING'";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Approve a content proposal with a manager note
    public static boolean approveProposal(int proposalId, int managerId, String managerNote) {
        String sql = "UPDATE content_proposals SET status = 'APPROVED', reviewed_by = ?, manager_note = ?, reviewed_at = CURRENT_TIMESTAMP " +
                     "WHERE proposal_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            ps.setString(2, managerNote);
            ps.setInt(3, proposalId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Approve a content proposal without note
    public static boolean approveProposal(int proposalId, int managerId) {
        return approveProposal(proposalId, managerId, null);
    }

    // Reject a content proposal with a manager note
    public static boolean rejectProposal(int proposalId, int managerId, String managerNote) {
        String sql = "UPDATE content_proposals SET status = 'REJECTED', reviewed_by = ?, manager_note = ?, reviewed_at = CURRENT_TIMESTAMP " +
                     "WHERE proposal_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            ps.setString(2, managerNote);
            ps.setInt(3, proposalId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Reject a content proposal without note
    public static boolean rejectProposal(int proposalId, int managerId) {
        return rejectProposal(proposalId, managerId, null);
    }

    // Get all stream schedules
    public static ResultSet getAllSchedules() {
        String sql = "SELECT s.schedule_id, u.username, v.stage_name, s.title, s.scheduled_at, s.platform, s.status " +
                     "FROM stream_schedules s " +
                     "JOIN vtubers v ON s.vtuber_id = v.user_id " +
                     "JOIN users u ON v.user_id = u.user_id " +
                     "ORDER BY s.scheduled_at";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}
