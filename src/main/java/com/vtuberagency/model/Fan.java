package com.vtuberagency.model;

import com.vtuberagency.model.*;

public class Fan extends User {
  private String displayName;
  private String bio;

  public Fan(int userId, String username) {
    super(userId, username);
  }

  public Fan(int userId, String username, String displayName) {
    this(userId, username, displayName, null);
  }

  public Fan(int userId, String username, String displayName, String bio) {
    super(userId, username);
    this.displayName = displayName;
    this.bio = bio;
  }

  public UserRole getRole() {
    return UserRole.FAN;
  }

  public String getDisplayName() {
    return displayName;
  }

  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public String getBio() {
    return bio;
  }

  public void setBio(String bio) {
    this.bio = bio;
  }

}
