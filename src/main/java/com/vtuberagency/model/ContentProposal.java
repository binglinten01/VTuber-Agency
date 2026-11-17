package com.vtuberagency.model;

public class ContentProposal {
  public enum proposalStatus {
    APPROVED, PENDING, REJECTED
  }

  public enum contentCategory {
    GAMING, JUST_CHATTING, MUSIC, ASMR, ART, EDUCATIONAL,
    REACTION, COOKING, ROLEPLAY, COLLABORATION, SPECIAL_EVENT 
  }

  private int id;
  private String title;
  private String description;
  private String vtuberId;
  private contentCategory category;
  private proposalStatus status;
  private String managerNote;
}