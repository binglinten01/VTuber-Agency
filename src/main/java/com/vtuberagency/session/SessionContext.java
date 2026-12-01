package com.vtuberagency.session;

import com.vtuberagency.model.*;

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

  public static User requireManager() {
    if (user == null)
      throw new SecurityException("Please log in.");
    if (user.getRole() != UserRole.MANAGER)
      throw new SecurityException("Manager access required.");

    return user;
  }

  public static User requireVtuber() {
    if (user == null)
      throw new SecurityException("Please log in.");
    if (user.getRole() != UserRole.VTUBER)
      throw new SecurityException("Vtuber access required.");

    return user;
  }

  public static User requireFan() {
    if (user == null)
      throw new SecurityException("Please log in.");
    if (user.getRole() != UserRole.FAN)
      throw new SecurityException("Fan access required.");

    return user;
  }
}
