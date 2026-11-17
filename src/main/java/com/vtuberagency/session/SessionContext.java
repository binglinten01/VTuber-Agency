package com.vtuberagency.session;

import com.vtuberagency.model.AuthenticatedUser;

public class SessionContext {
  private static AuthenticatedUser user;

  public static void setUser(AuthenticatedUser user) {
    SessionContext.user = user;
  }

  public static AuthenticatedUser getUser() {
    return user;
  }

  public static void clear() {
    user = null;
  }
}