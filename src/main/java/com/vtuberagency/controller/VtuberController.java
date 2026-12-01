package com.vtuberagency.controller;

import java.util.ArrayList;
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

    try (rows) {
      if (!rows.next())
        throw new IllegalStateException("VTuber profile not found.");

      String statusValue = rows.getString("talent_status");
      TalentStatus status = statusValue == null ? null : TalentStatus.valueOf(statusValue);
      Integer followerCount = rows.getObject("follower_count", Integer.class);
      // The current query does not return managed_by. Keep the session value.
      Vtuber profile = new Vtuber(user.getUserId(), rows.getString("username"),
          rows.getString("stage_name"), rows.getString("bio"), status,
          rows.getDate("debut_date"), user.getManagerId(), followerCount);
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

    // When ready, import com.vtuberagency.database.*; and replace false with:
    // VTuberFunction.updateProfile(user.getUserId(), username, stageName, bio)
    // Save both tables in one transaction. Return false for a taken username
    // or if the profile could not be updated. Bio is optional.
    boolean res = false;

    if (res) {
      user.setUsername(username);
      user.setStageName(stageName);
      user.setBio(bio);
    }

    return res;
  }
}
