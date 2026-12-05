package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class FanController {
  public static ArrayList<Vtuber> getAllVTubers() {
    SessionContext.requireFan();
    ArrayList<Vtuber> vtubers = new ArrayList<>();
    ResultSet rows = UtilityFunction.getAllVTubers();
    if (rows == null)
      throw new IllegalStateException("Failed to load VTubers.");

    try {
      while (rows.next()) {
        int userId = rows.getInt("user_id");
        String username = rows.getString("username");
        String stageName = rows.getString("stage_name");
        String statusValue = rows.getString("talent_status");
        TalentStatus status = null;
        if (statusValue != null)
          status = TalentStatus.valueOf(statusValue);
        Date debutDate = rows.getDate("debut_date");
        Integer managerId = rows.getInt("managed_by");
        if (rows.wasNull())
          managerId = null;
        Integer followerCount = rows.getInt("follower_count");
        if (rows.wasNull())
          followerCount = null;

        Vtuber vtuber = new Vtuber(userId, username, stageName, status,
            debutDate, managerId, followerCount);
        vtubers.add(vtuber);
      }

      return vtubers;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load VTubers.", e);
    }
  }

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
        String statusValue = rows.getString("talent_status");
        TalentStatus status = null;
        if (statusValue != null)
          status = TalentStatus.valueOf(statusValue);
        Date debutDate = rows.getDate("debut_date");
        Integer managerId = rows.getInt("managed_by");
        if (rows.wasNull())
          managerId = null;
        Integer followerCount = rows.getInt("follower_count");
        if (rows.wasNull())
          followerCount = null;

        Vtuber vtuber = new Vtuber(userId, username, stageName, status,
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

      Fan profile = new Fan(userId, username, displayName);
      SessionContext.setUser(profile);
      return profile;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load fan profile.", e);
    }
  }
}
