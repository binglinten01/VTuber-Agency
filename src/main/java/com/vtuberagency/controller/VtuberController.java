package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class VtuberController {
  public static ArrayList<PollResult> getPollResults(int pollId) {
    SessionContext.requireVtuber();
    ArrayList<PollResult> results = new ArrayList<>();
    ResultSet rows = VTuberFunction.getPollResults(pollId);
    if (rows == null)
      throw new IllegalStateException("Failed to load poll results.");

    try {
      while (rows.next()) {
        String optionText = rows.getString("option_text");
        long votes = rows.getLong("votes");

        PollResult result = new PollResult(optionText, votes);
        results.add(result);
      }

      return results;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load poll results.", e);
    }
  }

  public static ArrayList<Poll> getPolls() {
    User user = SessionContext.requireVtuber();
    ArrayList<Poll> polls = new ArrayList<>();
    ResultSet rows = VTuberFunction.getPollsByVTuber(user.getUserId());
    if (rows == null)
      throw new IllegalStateException("Failed to load polls.");

    try {
      while (rows.next()) {
        int pollId = rows.getInt("poll_id");
        String stageName = rows.getString("stage_name");
        String question = rows.getString("question");
        Timestamp expiresAt = rows.getTimestamp("expires_at");

        Poll poll = new Poll(pollId, stageName, question, expiresAt);
        polls.add(poll);
      }

      return polls;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load polls.", e);
    }
  }

  public static ArrayList<String> validatePollInput(String question, String firstOption,
      String secondOption, Timestamp expiresAt) {
    ArrayList<String> errors = new ArrayList<>();

    if (question == null || question.isBlank())
      errors.add("Question is required.");

    if (firstOption == null || firstOption.isBlank() || secondOption == null || secondOption.isBlank())
      errors.add("Both poll options are required.");
    else if (firstOption.trim().equalsIgnoreCase(secondOption.trim()))
      errors.add("Poll options must be different.");

    if (expiresAt == null)
      errors.add("Poll end time is required.");
    else if (!expiresAt.after(new Timestamp(System.currentTimeMillis())))
      errors.add("Poll end time must be in the future.");

    return errors;
  }

  public static boolean createPoll(String question, String firstOption, String secondOption,
      Timestamp expiresAt) {
    User user = SessionContext.requireVtuber();

    ArrayList<String> errors = validatePollInput(question, firstOption, secondOption, expiresAt);
    if (errors.size() != 0)
      return false;

    int pollId = VTuberFunction.createPoll(user.getUserId(), question.trim(), expiresAt);
    if (pollId == -1)
      return false;

    boolean firstSaved = VTuberFunction.addPollOption(pollId, firstOption.trim());
    if (!firstSaved)
      return false;

    boolean secondSaved = VTuberFunction.addPollOption(pollId, secondOption.trim());
    return secondSaved;
  }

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
      String statusValue = rows.getString("talent_status");
      TalentStatus status = TalentStatus.valueOf(statusValue);
      Integer followerCount = rows.getInt("follower_count");
      Date debutDate = rows.getDate("debut_date");
      Integer managerId = rows.getInt("manager_id");
      if (rows.wasNull())
        managerId = null;

      Vtuber profile = new Vtuber(userId, username, stageName, status,
          debutDate, managerId, followerCount);
      SessionContext.setUser(profile);
      return profile;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load VTuber profile.", e);
    }
  }

  public static ArrayList<String> validateProfileInput(String username) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username is required.");

    return errors;
  }

  public static boolean updateProfile(String username) {
    User user = SessionContext.requireVtuber();

    ArrayList<String> errors = validateProfileInput(username);
    if (errors.size() != 0)
      return false;

    boolean res = UserFunction.updateUsername(user.getUserId(), username);
    if (res)
      user.setUsername(username);

    return res;
  }
}
