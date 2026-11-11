package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.password4j.Password;
import com.password4j.Hash;

public class AuthController {
  public ArrayList<String> validateInput(String username, String password) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username required");
    if (password == null || password.isBlank())
      errors.add("Password required");

    return errors;
  }

  public String login(String username, String password) {
    ArrayList<String> errors = validateInput(username, password);

    if (errors.size() != 0)
      return String.join("\n", errors);

    try {
      // Check for the user in the db

      // Check for the password hash

      return "Logined successfully";
    } catch (Exception e) {
      System.out.println(e.getMessage());
      return "Internal server error";
    }
  }

  public String register(String username, String password) {
    ArrayList<String> errors = validateInput(username, password);

    if (errors.size() != 0)
      return String.join("\n", errors);

    try {
      // Check for the same username in the db

      String hashed = Password.hash(password).withBcrypt().getResult();

      // Store it in db

      return "Registered successfully";
    } catch (Exception e) {
      System.out.println(e.getMessage());
      return "Internal server error";
    }
  }
}
