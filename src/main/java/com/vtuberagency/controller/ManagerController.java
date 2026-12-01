package com.vtuberagency.controller;

import java.util.ArrayList;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class ManagerController {
  public static Manager getProfile() {
    User user = SessionContext.requireManager();

    // Import com.vtuberagency.database.*; and replace null with:
    // ManagerFunction.getManagerProfile(user.getUserId())
    // Expected columns: username, hire_date, salary, number_of_talents.
    ResultSet rows = null;
    if (rows == null)
      throw new IllegalStateException("Manager profile loading is not connected yet.");

    try (rows) {
      if (!rows.next())
        throw new IllegalStateException("Manager profile not found.");

      double salaryValue = rows.getDouble("salary");
      Double salary = rows.wasNull() ? null : salaryValue;
      Integer numberOfTalents = rows.getObject("number_of_talents", Integer.class);

      Manager profile = new Manager(user.getUserId(), rows.getString("username"),
          rows.getDate("hire_date"), salary, numberOfTalents);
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

    // When the database method is ready, import com.vtuberagency.database.*;
    // Replace false below with UserFunction.updateUsername(user.getUserId(), username).
    // That method should return false if the username is taken or no user was updated.
    boolean res = false;

    if (res)
      user.setUsername(username);

    return res;
  }
}
