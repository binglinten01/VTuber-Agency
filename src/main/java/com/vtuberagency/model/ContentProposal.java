package com.vtuberagency.model;

import com.vtuberagency.model.ProposalStatus;

public class ContentProposal {
  private int id;
  private String title;
  private String description;
  private String vtuber;
  private ProposalStatus status;
  private String managerNote;

  public ContentProposal(int id, String title, String vtuber) {
    this.id = id;
    this.title = title;
    this.vtuber = vtuber;
    this.status = ProposalStatus.PENDING;
  }

  public int getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getDesc() {
    return description;
  }

  public String getVtuber() {
    return vtuber;
  }

  public String getManagerNote() {
    return managerNote;
  }
}