package com.vtuberagency.model;

import java.sql.Timestamp;

public class Poll {
  private int pollId;
  private String stageName;
  private String question;
  private Timestamp expiresAt;

  public Poll(int pollId, String stageName, String question, Timestamp expiresAt) {
    this.pollId = pollId;
    this.stageName = stageName;
    this.question = question;
    this.expiresAt = expiresAt;
  }

  public int getPollId() {
    return pollId;
  }

  public String getStageName() {
    return stageName;
  }

  public String getQuestion() {
    return question;
  }

  public Timestamp getExpiresAt() {
    return expiresAt;
  }
}
