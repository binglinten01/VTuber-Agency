package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class VtuberController {
  public static Vtuber getProfile() {
    Vtuber user = (Vtuber) SessionContext.requireVtuber();
    ResultSet rows = VTuberFunction.getVTuberProfile(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load VTuber profile.");

    try {
      if (!rows.next())
        throw new IllegalStateException("VTuber profile not found.");

      int userId = user.getUserId();
      String username = rows.getString("username");
      String stageName = rows.getString("stage_name");
      String bio = rows.getString("bio");
      String statusValue = rows.getString("talent_status");
      TalentStatus status = TalentStatus.valueOf(statusValue);
      Integer followerCount = rows.getInt("follower_count");
      Date debutDate = rows.getDate("debut_date");
      Integer managerId = rows.getInt("manager_id");
      if (rows.wasNull())
        managerId = null;

      Vtuber profile = new Vtuber(userId, username, stageName, bio, status,
          debutDate, managerId, followerCount);
      SessionContext.setUser(profile);
      return profile;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load VTuber profile.", e);
    }
  }

  public static ArrayList<String> validateProfileInput(String username, String stageName) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username is required.");

    if (stageName == null || stageName.isBlank())
      errors.add("Stage name is required.");

    return errors;
  }

  public static boolean updateProfile(String username, String stageName, String bio) {
    Vtuber user = (Vtuber) SessionContext.requireVtuber();

    ArrayList<String> errors = validateProfileInput(username, stageName);
    if (errors.size() != 0)
      return false;

    boolean usernameSaved = UserFunction.updateUsername(user.getUserId(), username);
    if (!usernameSaved)
      return false;

    user.setUsername(username);
    boolean res = VTuberFunction.updateVTuberProfile(user.getUserId(), stageName, bio);

    if (res) {
      user.setStageName(stageName);
      user.setBio(bio);
    }

    return res;
  }
}
