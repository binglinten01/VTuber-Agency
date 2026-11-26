package com.vtuberagency.controller;

import java.util.List;
import java.sql.ResultSet;
import com.vtuberagency.model.ContentProposal;
import com.vtuberagency.database.ManagerFunction;

class ProposalController {
  public static List<ContentProposal> getProposals() {
    List<ContentProposal> proposals = new ArrayList<>();
    ResultSet rows = Manager.getPendingProposals();

    while (rows.next()) {
      int id = rows.getInt("proposal_id");
      String title = rows.getString("title");
      String vtuber = rows.getString("username");

      proposals.add(new ContentProposal(id, title, vtuber));
    }

    return proposals;
  }
  
  public static ContentProposal getProposalById(int id) {
    
  }

  // public static boolean acceptProposal(int id) {}
  // public static boolean acceptProposal(int id, String note) {}
  // public static boolean rejectProposal(int id) {}
  // public static boolean rejectProposal(int id, String note) {}
}