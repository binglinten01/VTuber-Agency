package com.vtuberagency.controller;

import java.util.ArrayList;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class FanController {
  public static boolean followVTuber(int vtuberId) {
    User user = SessionContext.requireFan();

    boolean res = FanFunction.followVTuber(user.getUserId(), vtuberId);

    return res;
  }

  public static boolean unfollowVTuber(int vtuberId) {
    User user = SessionContext.requireFan();

    boolean res = FanFunction.unfollowVTuber(user.getUserId(), vtuberId);

    return res;
  }

  public static Fan getProfile() {
    User user = SessionContext.requireFan();
    ResultSet rows = FanFunction.getFanProfile(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load fan profile.");

    try (rows) {
      if (!rows.next())
        throw new IllegalStateException("Fan profile not found.");

      int userId = user.getUserId();
      String username = rows.getString("username");
      String displayName = rows.getString("display_name");
      String bio = rows.getString("bio");

      Fan profile = new Fan(userId, username, displayName, bio);
      SessionContext.setUser(profile);
      return profile;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load fan profile.", e);
    }
  }

  public static ArrayList<String> validateProfileInput(String username, String displayName) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username is required.");
    if (displayName != null && displayName.length() > 100)
      errors.add("Display name must be at most 100 characters.");

    return errors;
  }

  public static boolean updateProfile(String username, String displayName, String bio) {
    Fan user = (Fan) SessionContext.requireFan();

    ArrayList<String> errors = validateProfileInput(username, displayName);
    if (errors.size() != 0)
      return false;

    boolean res = FanFunction.updateProfile(user.getUserId(), username, displayName, bio);

    if (res) {
      user.setUsername(username);
      user.setDisplayName(displayName);
      user.setBio(bio);
    }

    return res;
  }
}
