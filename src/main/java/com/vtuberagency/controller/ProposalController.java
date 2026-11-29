package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.model.UserRole;
import com.vtuberagency.model.User;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.database.ManagerFunction;

public class ProposalController {
  public static ArrayList<ContentProposal> getProposals() {
    ArrayList<ContentProposal> proposals = new ArrayList<>();
    ResultSet rows = ManagerFunction.getPendingProposals();

    if (rows == null) {
      throw new IllegalStateException("Failed to load proposals.");
    }

    try {
      while (rows.next()) {
        int id = rows.getInt("proposal_id");
        String title = rows.getString("title");
        String description = rows.getString("description");
        String vtuber = rows.getString("username");
        Date submittedAt = rows.getTimestamp("submitted_at");

        proposals.add(new ContentProposal(id, title, description, vtuber, submittedAt));
      }

      return proposals;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load proposals.", e);
    }
  }
  
  public static boolean acceptProposal(int proposalId) {
    User user = SessionContext.getUser();

    if (user == null)
      throw new IllegalStateException("Please log in.");
    if (user.getRole() != UserRole.MANAGER)
      throw new SecurityException("Manager access required.");

    boolean res = ManagerFunction.approveProposal(proposalId, user.getUserId());
    return res;
  }

  public static boolean acceptProposal(int proposalId, String note) {
    User user = SessionContext.getUser();

    if (user == null)
      throw new IllegalStateException("Please log in.");
    if (user.getRole() != UserRole.MANAGER)
      throw new SecurityException("Manager access required.");

    boolean res = ManagerFunction.approveProposal(proposalId, user.getUserId(), note);

    return res;
  }

  public static boolean rejectProposal(int proposalId) {
    User user = SessionContext.getUser();

    if (user == null)
      throw new IllegalStateException("Please log in.");
    if (user.getRole() != UserRole.MANAGER)
      throw new SecurityException("Manager access required.");

    boolean res = ManagerFunction.rejectProposal(proposalId, user.getUserId());

    return res;
  }

  public static boolean rejectProposal(int proposalId, String note) {
    User user = SessionContext.getUser();

    if (user == null)
      throw new IllegalStateException("Please log in.");
    if (user.getRole() != UserRole.MANAGER)
      throw new SecurityException("Manager access required.");

    boolean res = ManagerFunction.rejectProposal(proposalId, user.getUserId(), note);

    return res;
  }
}