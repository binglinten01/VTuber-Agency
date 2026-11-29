package com.vtuberagency.model;

import com.vtuberagency.model.UserRole;

public class Fan extends User {
  public Fan(int userId, String username) {
    super(userId, username);
  }

  public UserRole getRole() {
    return UserRole.FAN;
  }
}