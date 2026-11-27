package com.vtuberagency.model;

import com.vtuberagency.model.UserRole;

public abstract class User {
  private final int userId;
  private final String username;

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

  public abstract UserRole getRole();
}