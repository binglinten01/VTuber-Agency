package com.vtuberagency.model;

import com.vtuberagency.model.UserRole;

public class Manager extends User {
  public Manager(int userId, String username) {
    super(userId, username);
  }

  public UserRole getRole() {
    return UserRole.MANAGER;
  }
}