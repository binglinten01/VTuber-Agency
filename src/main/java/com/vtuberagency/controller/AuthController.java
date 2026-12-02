package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.sql.ResultSet;
import com.password4j.Password;
import com.password4j.Hash;
import com.vtuberagency.database.*;
import com.vtuberagency.session.*;
import com.vtuberagency.model.*;
import com.vtuberagency.exception.*;

public class AuthController {
  public static void logout() {
    SessionContext.clear();
  }

  public static ArrayList<String> validateInput(String username, String password) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username required.");
    if (password == null || password.isBlank())
      errors.add("Password required.");

    return errors;
  }

  public static String login(String username, String password) {
    ArrayList<String> errors = validateInput(username, password);

    if (errors.size() != 0)
      return String.join("\n", errors);

    try {
      ResultSet rows = UserFunction.loginUser(username);
      if (!rows.next())
        throw new InvalidCredentialsException("Invalid credentials.");

      int userId = rows.getInt("user_id");
      String user = rows.getString("username");
      String hash = rows.getString("password_hash");
      String role = rows.getString("role");

      if (!Password.check(password, hash).withBcrypt())
        throw new InvalidCredentialsException("Invalid credentials.");

      User authUser;

      switch (role) {
        case "VTUBER":
          authUser = new Vtuber(userId, user);
          break;
        case "MANAGER":
          authUser = new Manager(userId, user);
          break;
        case "FAN":
          authUser = new Fan(userId, user);
          break;
        default:
          throw new IllegalStateException("There is no such role.");
      }

      SessionContext.setUser(authUser);

      return "Logined successfully.";
    } catch (InvalidCredentialsException e) {
      return e.getMessage();
    } catch (Exception e) {
      System.out.println(e.getMessage());
      return "Internal server error.";
    }
  }

  public static String register(String username, String password, UserRole role) {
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

  public static String register(String username, String password) {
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
