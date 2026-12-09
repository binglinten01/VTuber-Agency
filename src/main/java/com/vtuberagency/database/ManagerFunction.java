package com.vtuberagency.database;

import java.sql.*;
import java.util.ArrayList;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.ProposalStatus;

public class ManagerFunction {
    // Manager profile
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

    // SQL and methods for loading pending proposals
    private static final String PENDING_PROPOSALS_SQL =
            "SELECT cp.proposal_id, u.username, cp.title, cp.description, cp.manager_note, cp.submitted_at " +
            "FROM content_proposals cp JOIN users u ON cp.vtuber_id = u.user_id " +
            "WHERE cp.status = 'PENDING' ORDER BY cp.submitted_at, cp.proposal_id";

    // Load pending proposals
    /** Returns detached pending records and closes all JDBC resources before returning. */
    public static ArrayList<ContentProposal> loadPendingProposals() throws SQLException {
        try (Connection connection = connect.openConnection()) {
            return loadPendingProposals(connection);
        }
    }

    static ArrayList<ContentProposal> loadPendingProposals(Connection connection) throws SQLException {
        ArrayList<ContentProposal> proposals = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(PENDING_PROPOSALS_SQL);
             ResultSet rows = ps.executeQuery()) {
            while (rows.next()) {
                proposals.add(new ContentProposal(rows.getInt("proposal_id"), rows.getString("title"),
                        rows.getString("description"), rows.getString("username"),
                        rows.getTimestamp("submitted_at"),
                        ProposalStatus.PENDING
                        ));
            }
        }
        return proposals;
    }

    // Shared implementation for approving or rejecting a pending proposal
    static boolean reviewProposal(Connection connection, int proposalId, int managerId,
                                  String status, String note) throws SQLException {
        if (proposalId <= 0 || managerId <= 0
                || !("APPROVED".equals(status) || "REJECTED".equals(status))
                || ("REJECTED".equals(status) && (note == null || note.isBlank()))) return false;
        String statusSql = "APPROVED".equals(status) ? "'APPROVED'" : "'REJECTED'";
        String sql = "UPDATE content_proposals SET status = " + statusSql + ", reviewed_by = ?, manager_note = ?, " +
                     "reviewed_at = CURRENT_TIMESTAMP WHERE proposal_id = ? AND status = 'PENDING'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, managerId);
            ps.setString(2, note);
            ps.setInt(3, proposalId);
            return ps.executeUpdate() == 1;
        }
    }

    // Approve a content proposal with a manager note
    public static boolean approveProposal(int proposalId, int managerId, String managerNote) {
        try (Connection connection = connect.openConnection()) {
            return reviewProposal(connection, proposalId, managerId, "APPROVED", managerNote);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Reject a content proposal with a manager note
    public static boolean rejectProposal(int proposalId, int managerId, String managerNote) {
        if (managerNote == null || managerNote.isBlank()) return false;
        try (Connection connection = connect.openConnection()) {
            return reviewProposal(connection, proposalId, managerId, "REJECTED", managerNote.trim());
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}
