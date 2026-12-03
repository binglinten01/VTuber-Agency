package com.vtuberagency.model;

public class PollOption {
  private int optionId;
  private String optionText;

  public PollOption(int optionId, String optionText) {
    this.optionId = optionId;
    this.optionText = optionText;
  }

  public int getOptionId() {
    return optionId;
  }

  public String getOptionText() {
    return optionText;
  }
}
