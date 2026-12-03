package com.vtuberagency.model;

public class PollResult {
  private String optionText;
  private long votes;

  public PollResult(String optionText, long votes) {
    this.optionText = optionText;
    this.votes = votes;
  }

  public String getOptionText() {
    return optionText;
  }

  public long getVotes() {
    return votes;
  }
}
