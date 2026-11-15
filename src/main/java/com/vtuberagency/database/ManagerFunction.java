package com.vtuberagency.database;

import java.sql.*;

public class ManagerFunction {

    // Get all VTubers managed by a manager
    public static ResultSet getVTubersByManager(int managerId) {
        String sql = "SELECT u.username, v.stage_name, v.talent_status, v.debut_date " +
                     "FROM vtubers v JOIN users u ON v.vtuber_id = u.user_id " +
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

    // Assign a VTuber to a manager
    public static boolean assignVTuber(int vtuberId, int managerId) {
        String sql = "UPDATE vtubers SET managed_by = ? WHERE vtuber_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            ps.setInt(2, vtuberId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get all pending content proposals
    public static ResultSet getPendingProposals() {
        String sql = "SELECT cp.proposal_id, u.username, cp.title, cp.description, cp.submitted_at " +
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

    // Approve a content proposal
    public static boolean approveProposal(int proposalId, int managerId) {
        String sql = "UPDATE content_proposals SET status = 'APPROVED', reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP " +
                     "WHERE proposal_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            ps.setInt(2, proposalId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Reject a content proposal
    public static boolean rejectProposal(int proposalId, int managerId) {
        String sql = "UPDATE content_proposals SET status = 'REJECTED', reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP " +
                     "WHERE proposal_id = ?";
        try {
            PreparedStatement ps = connect.getConnection().prepareStatement(sql);
            ps.setInt(1, managerId);
            ps.setInt(2, proposalId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get all stream schedules
    public static ResultSet getAllSchedules() {
        String sql = "SELECT u.username, v.stage_name, s.title, s.scheduled_at, s.platform, s.status " +
                     "FROM stream_schedules s " +
                     "JOIN vtubers v ON s.vtuber_id = v.vtuber_id " +
                     "JOIN users u ON v.vtuber_id = u.user_id " +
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
