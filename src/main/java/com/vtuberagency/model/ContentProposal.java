package com.vtuberagency.model;

import com.vtuberagency.model.ProposalStatus;
import java.util.Date;

public class ContentProposal {
  private int id;
  private String title;
  private String description;
  private String vtuber;
  private ProposalStatus status;
  private String managerNote;
  private Date submittedAt;
  private Date reviewedAt;

  public ContentProposal(int id, String title, String description, String vtuber, Date submittedAt) {
    this.id = id;
    this.title = title;
    this.description = description;
    this.vtuber = vtuber;
    this.status = ProposalStatus.PENDING;
    this.submittedAt = submittedAt;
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

  public Date getSubmittedAt() {
    return submittedAt;
  }

  public Date getReviewedAt() {
    return reviewedAt;
  }

  public void setReviewedAt() {
    reviewedAt = new Date();
  }

  public String getStatus() {
    return status.name();
  }

  public void setStatus(ProposalStatus status) {
    this.status = status;
  }
}