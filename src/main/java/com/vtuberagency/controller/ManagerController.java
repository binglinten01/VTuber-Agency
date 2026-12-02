package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;
import com.vtuberagency.database.*;

public class ManagerController {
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
