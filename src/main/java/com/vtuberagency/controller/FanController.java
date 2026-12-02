package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class FanController {
  public static ArrayList<Vtuber> getFollowedVTubers() {
    User user = SessionContext.requireFan();
    ArrayList<Vtuber> vtubers = new ArrayList<>();
    ResultSet rows = FanFunction.getFollowedVTubers(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load followed VTubers.");

    try {
      while (rows.next()) {
        int userId = rows.getInt("user_id");
        String username = rows.getString("username");
        String stageName = rows.getString("stage_name");
        String bio = rows.getString("bio");
        String statusValue = rows.getString("talent_status");
        TalentStatus status = TalentStatus.valueOf(statusValue);
        Date debutDate = rows.getDate("debut_date");
        Integer managerId = rows.getInt("managed_by");
        if (rows.wasNull())
          managerId = null;
        Integer followerCount = rows.getInt("follower_count");

        Vtuber vtuber = new Vtuber(userId, username, stageName, bio, status,
            debutDate, managerId, followerCount);
        vtubers.add(vtuber);
      }

      return vtubers;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load followed VTubers.", e);
    }
  }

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

    try {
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

    ResultSet rows = FanFunction.getFanProfile(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load fan profile.");

    try {
      if (!rows.next())
        throw new IllegalStateException("Fan profile not found.");

      // Keep these settings unchanged while editing the profile fields.
      boolean notificationsEnabled = rows.getBoolean("notifications_enabled");
      boolean publicProfile = rows.getBoolean("public_profile");
      rows.close();

      boolean usernameSaved = UserFunction.updateUsername(user.getUserId(), username);
      if (!usernameSaved)
        return false;

      user.setUsername(username);
      boolean res = FanFunction.updateFanProfile(user.getUserId(), displayName, bio,
          notificationsEnabled, publicProfile);

      if (res) {
        user.setDisplayName(displayName);
        user.setBio(bio);
      }

      return res;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load fan profile.", e);
    }
  }
}
