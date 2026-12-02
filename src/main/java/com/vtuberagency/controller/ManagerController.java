package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;
import com.vtuberagency.database.*;

public class ManagerController {
  public static ArrayList<Vtuber> getManagedVTubers() {
    User user = SessionContext.requireManager();
    int managerId = user.getUserId();
    ArrayList<Vtuber> vtubers = new ArrayList<>();
    // The database query needs user_id and bio in addition to its current columns.
    ResultSet rows = ManagerFunction.getVTubersByManager(managerId);
    if (rows == null)
      throw new IllegalStateException("Failed to load managed VTubers.");

    try (rows) {
      while (rows.next()) {
        int userId = rows.getInt("user_id");
        String username = rows.getString("username");
        String stageName = rows.getString("stage_name");
        String bio = rows.getString("bio");
        String statusValue = rows.getString("talent_status");
        TalentStatus status = statusValue == null ? null : TalentStatus.valueOf(statusValue);
        Date debutDate = rows.getDate("debut_date");
        Integer followerCount = rows.getInt("follower_count");

        Vtuber vtuber = new Vtuber(userId, username, stageName, bio, status,
            debutDate, managerId, followerCount);
        vtubers.add(vtuber);
      }

      return vtubers;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load managed VTubers.", e);
    }
  }

  public static boolean assignVTuber(int vtuberId) {
    User user = SessionContext.requireManager();

    boolean res = ManagerFunction.assignVTuber(vtuberId, user.getUserId());

    return res;
  }

  public static Manager getProfile() {
    User user = SessionContext.requireManager();

    ResultSet rows = ManagerFunction.getManagerProfile(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load manager profile.");

    try (rows) {
      if (!rows.next())
        throw new IllegalStateException("Manager profile not found.");

      int userId = user.getUserId();
      String username = rows.getString("username");
      Date hireDate = rows.getDate("hire_date");
      Double salary = rows.getDouble("salary");
      Integer numberOfTalents = rows.getInt("number_of_talents");

      Manager profile = new Manager(userId, username, hireDate, salary, numberOfTalents);
      SessionContext.setUser(profile);
      return profile;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load manager profile.", e);
    }
  }

  public static ArrayList<String> validateProfileInput(String username) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username is required.");

    return errors;
  }

  public static boolean updateProfile(String username) {
    User user = SessionContext.requireManager();

    ArrayList<String> errors = validateProfileInput(username);
    if (errors.size() != 0)
      return false;

    boolean res = UserFunction.updateUsername(user.getUserId(), username);

    if (res)
      user.setUsername(username);

    return res;
  }
}
