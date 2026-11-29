package com.vtuberagency.model;

import com.vtuberagency.model.UserRole;

public class Vtuber extends User {
  public Vtuber(int userId, String username) {
    super(userId, username);
  }

  public UserRole getRole() {
    return UserRole.VTUBER;
  }
}