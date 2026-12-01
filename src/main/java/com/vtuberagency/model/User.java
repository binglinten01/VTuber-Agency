package com.vtuberagency.model;

import com.vtuberagency.model.*;

public abstract class User {
  private final int userId;
  private String username;

  protected User(int userId, String username) {
    this.userId = userId;
    this.username = username;
  }

  public int getUserId() {
    return userId;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public abstract UserRole getRole();
}
