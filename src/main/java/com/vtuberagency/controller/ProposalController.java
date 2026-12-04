package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;
import com.vtuberagency.database.*;

public class ProposalController {
  public static ArrayList<ContentProposal> getProposalHistory() {
    User user = SessionContext.requireVtuber();
    ArrayList<ContentProposal> proposals = new ArrayList<>();
    ResultSet rows = VTuberFunction.getProposalsByVTuber(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load proposal history.");

    try {
      while (rows.next()) {
        int id = rows.getInt("proposal_id");
        String title = rows.getString("title");
        String description = rows.getString("description");
        String vtuber = user.getUsername();
        Date submittedAt = rows.getTimestamp("submitted_at");
        String statusValue = rows.getString("status");
        ProposalStatus status = null;
        if (statusValue != null)
          status = ProposalStatus.valueOf(statusValue);
        String managerNote = rows.getString("manager_note");
        Date reviewedAt = rows.getTimestamp("reviewed_at");

        ContentProposal proposal = new ContentProposal(id, title, description, vtuber,
            submittedAt, status, managerNote, reviewedAt);
        proposals.add(proposal);
      }

      return proposals;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load proposal history.", e);
    }
  }

  public static ReviewOperations forCurrentManager() {
    User user = SessionContext.requireManager();
    return new ReviewOperations(user.getUserId());
  }

  public static class ReviewOperations {
    private final int managerId;

    private ReviewOperations(int managerId) {
      this.managerId = managerId;
    }

    public ArrayList<ContentProposal> loadPending() {
      try {
        return ManagerFunction.loadPendingProposals();
      } catch (SQLException e) {
        throw new IllegalStateException("Failed to load proposals.", e);
      }
    }

    public boolean approve(int proposalId, String note) {
      if (proposalId <= 0)
        return false;

      if (note != null) {
        note = note.trim();
        if (note.isBlank())
          note = null;
      }

      boolean res = ManagerFunction.approveProposal(proposalId, managerId, note);
      return res;
    }

    public boolean reject(int proposalId, String note) {
      if (proposalId <= 0)
        return false;
      if (note == null || note.isBlank())
        return false;

      String managerNote = note.trim();
      boolean res = ManagerFunction.rejectProposal(proposalId, managerId, managerNote);
      return res;
    }
  }

  public static ArrayList<ContentProposal> getProposals() {
    return forCurrentManager().loadPending();
  }

  public static boolean acceptProposal(int proposalId) {
    return acceptProposal(proposalId, null);
  }

  public static boolean acceptProposal(int proposalId, String note) {
    return forCurrentManager().approve(proposalId, note);
  }

  public static boolean rejectProposal(int proposalId) {
    return rejectProposal(proposalId, null);
  }

  public static boolean rejectProposal(int proposalId, String note) {
    return forCurrentManager().reject(proposalId, note);
  }

  public static ArrayList<String> validateProposalInput(String title, String description) {
    ArrayList<String> errors = new ArrayList<>();
    if (title == null || title.isBlank())
      errors.add("Title is required.");
    if (description == null || description.isBlank())
      errors.add("Description is required.");

    return errors;
  }

  public static boolean submitProposal(String title, String description) {
    User user = SessionContext.requireVtuber();

    ArrayList<String> errors = validateProposalInput(title, description);
    if (errors.size() != 0)
      return false;

    boolean res = VTuberFunction.submitProposal(user.getUserId(), title, description);

    return res;
  }
}
