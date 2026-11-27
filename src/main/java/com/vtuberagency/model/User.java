package com.vtuberagency.model;

import com.vtuberagency.model.UserRole;

abstract class User {
  private final int userId;
  private final String username;

  protected User(int userId, String username, UserRole role) {
    this.userId = userId;
    this.username = username;
    this.role = role;
  }

  public int getUserId() {
    return userId;
  }

  public String getUsername() {
    return username;
  }

  public abstract UserRole getRole();
}