package com.vtuberagency.session;

import com.vtuberagency.model.User;

public class SessionContext {
  private static User user;

  public static void setUser(User user) {
    SessionContext.user = user;
  }

  public static User getUser() {
    return user;
  }

  public static void clear() {
    user = null;
  }
}