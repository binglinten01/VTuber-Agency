package com.vtuberagency.ui;

import com.vtuberagency.controller.ProposalController;
import com.vtuberagency.database.VTuberFunction;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.ProposalStatus;
import com.vtuberagency.ui.Vtuber_proposalController.ProposalOperations;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Maps existing backend results for the creator captured when the page opens. */
public final class ExistingCreatorProposalOperations implements ProposalOperations {
    private final int creatorId;
    private final String fallbackName;

    ExistingCreatorProposalOperations(int creatorId, String fallbackName) {
        this.creatorId = creatorId;
        this.fallbackName = fallbackName;
    }

    @Override
    public Result load() throws SQLException {
        String creatorName = readCreatorName();
        ArrayList<ContentProposal> proposals = new ArrayList<ContentProposal>();
        try (ResultSet rows = requireRows(VTuberFunction.getProposalsByVTuber(creatorId));
             Statement statement = rows.getStatement()) {
            while (rows.next()) {
                ContentProposal proposal = new ContentProposal(rows.getInt("proposal_id"),
                        rows.getString("title"), rows.getString("description"), creatorName,
                        rows.getTimestamp("submitted_at"), ProposalStatus.valueOf(rows.getString("status")),
                        rows.getString("manager_note"), rows.getTimestamp("reviewed_at"));
                proposals.add(proposal);
            }
        }
        return new Result(creatorName, proposals);
    }

    private String readCreatorName() throws SQLException {
        // Close resources returned to the frontend, leaving the backend's shared connection open.
        try (ResultSet rows = requireRows(VTuberFunction.getVTuberProfile(creatorId));
             Statement statement = rows.getStatement()) {
            if (!rows.next()) {
                throw new SQLException("Creator profile not found.");
            }
            String name = rows.getString("stage_name");
            if (name == null || name.isBlank()) {
                name = rows.getString("username");
            }
            if (name == null || name.isBlank()) {
                name = fallbackName;
            }
            return name;
        }
    }

    @Override
    public boolean submit(String title, String description) {
        List<String> errors = ProposalController.validateProposalInput(title, description);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        // The explicit ID avoids selecting a later login session from a background request.
        return VTuberFunction.submitProposal(creatorId, title, description);
    }

    private ResultSet requireRows(ResultSet rows) throws SQLException {
        if (rows == null) {
            throw new SQLException("The backend could not load creator proposals.");
        }
        return rows;
    }

    public static class Result {
        private final String creatorName;
        private final ArrayList<ContentProposal> proposals;

        public Result(String creatorName, List<ContentProposal> proposals) {
            if (proposals == null) {
                throw new IllegalArgumentException("Proposal results must not be null.");
            }
            this.creatorName = creatorName;
            this.proposals = new ArrayList<ContentProposal>();
            for (ContentProposal proposal : proposals) {
                if (proposal == null || proposal.getId() <= 0) {
                    throw new IllegalArgumentException("A saved proposal ID is required.");
                }
                this.proposals.add(proposal);
            }
        }

        public String getCreatorName() { return creatorName; }
        public ArrayList<ContentProposal> getProposals() { return new ArrayList<ContentProposal>(proposals); }
    }

    /** A confirmed insert may be followed by an unavailable history read. */
    public static class Submission {
        private final boolean saved;
        private final Result result;

        public Submission(boolean saved, Result result) {
            this.saved = saved;
            this.result = result;
        }

        public boolean isSaved() { return saved; }
        public Result getResult() { return result; }
    }
}
