package com.vtuberagency.controller;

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

    try {
      if (!rows.next())
        throw new IllegalStateException("Manager profile not found.");

      int userId = user.getUserId();
      String username = rows.getString("username");
      Date hireDate = rows.getDate("hire_date");
      Double salary = rows.getDouble("salary");
      if (rows.wasNull())
        salary = null;
      Integer numberOfTalents = rows.getInt("number_of_talents");
      if (rows.wasNull())
        numberOfTalents = null;

      Manager profile = new Manager(userId, username, hireDate, salary, numberOfTalents);
      SessionContext.setUser(profile);
      return profile;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load manager profile.", e);
    }
  }

}
