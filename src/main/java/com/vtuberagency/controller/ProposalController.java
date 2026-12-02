package com.vtuberagency.controller;

import java.util.ArrayList;
import java.sql.SQLException;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;
import com.vtuberagency.database.*;

public class ProposalController {
  /** Operations bound to the manager authenticated when this object is created. */
  public interface ReviewOperations {
    java.util.List<ContentProposal> loadPending();
    boolean approve(int proposalId, String note);
    boolean reject(int proposalId, String note);
  }

  /** Capture on the UI thread before dispatching background work. */
  public static ReviewOperations forCurrentManager() {
    return new ManagerReview(SessionContext.requireManager().getUserId());
  }

  private static final class ManagerReview implements ReviewOperations {
    private final int managerId;

    private ManagerReview(int managerId) {
      this.managerId = managerId;
    }

    @Override
    public ArrayList<ContentProposal> loadPending() {
      try {
        return ManagerFunction.loadPendingProposals();
      } catch (SQLException e) {
        throw new IllegalStateException("Failed to load proposals.", e);
      }
    }

    @Override
    public boolean approve(int proposalId, String note) {
      return proposalId > 0 && ManagerFunction.approveProposal(proposalId, managerId,
          note == null || note.isBlank() ? null : note.trim());
    }

    @Override
    public boolean reject(int proposalId, String note) {
      return proposalId > 0 && note != null && !note.isBlank()
          && ManagerFunction.rejectProposal(proposalId, managerId, note.trim());
    }
  }

  public static ArrayList<ContentProposal> getProposals() {
    return new ArrayList<>(forCurrentManager().loadPending());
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
