package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.sql.ResultSet;
import com.password4j.Password;
import com.password4j.Hash;
import com.vtuberagency.database.UserFunction;
import com.vtuberagency.session.SessionContext;
import com.vtuberagency.model.AuthenticatedUser;
import com.vtuberagency.model.UserRole;

public class AuthController {
  public ArrayList<String> validateInput(String username, String password) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username required.");
    if (password == null || password.isBlank())
      errors.add("Password required.");

    return errors;
  }

  public String login(String username, String password) {
    ArrayList<String> errors = validateInput(username, password);

    if (errors.size() != 0)
      return String.join("\n", errors);

    try {
      ResultSet rows = UserFunction.loginUser(username);
      if (!rows.next())
        return "Invalid credentials.";

      int userId = rows.getInt("user_id");
      String user = rows.getString("username");
      String hash = rows.getString("password_hash");
      String role = rows.getString("role");

      if (!Password.check(password, hash).withBcrypt())
        return "Invalid credentials.";

      AuthenticatedUser authUser = new AuthenticatedUser(userId, user, role);
      SessionContext.setUser(authUser);

      return "Logined successfully.";
    } catch (Exception e) {
      System.out.println(e.getMessage());
      return "Internal server error.";
    }
  }

  public String register(String username, String password, UserRole role) {
    ArrayList<String> errors = validateInput(username, password);

    if (role == null) {
      errors.add("Role required.");
    }

    if (errors.size() != 0)
      return String.join("\n", errors);

    try {
      ResultSet rows = UserFunction.loginUser(username);
      if (rows.next())
        return "Username taken.";

      String hashed = Password.hash(password).withBcrypt().getResult();

      boolean res = UserFunction.registerUser(username, hashed, role.name());

      if (res)
        return "Registered successfully.";

      return "Registration failed.";
    } catch (Exception e) {
      System.out.println(e.getMessage());
      return "Internal server error.";
    }
  }

  public String register(String username, String password) {
    ArrayList<String> errors = validateInput(username, password);

    if (errors.size() != 0)
      return String.join("\n", errors);

    try {
      ResultSet rows = UserFunction.loginUser(username);
      if (rows.next())
        return "Username taken.";

      String hashed = Password.hash(password).withBcrypt().getResult();

      boolean res = UserFunction.registerUser(username, hashed, UserRole.FAN.name());

      if (res)
        return "Registered successfully.";

      return "Registration failed.";
    } catch (Exception e) {
      System.out.println(e.getMessage());
      return "Internal server error.";
    }
  }
}
