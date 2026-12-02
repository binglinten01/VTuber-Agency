package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class FanController {
  public static ArrayList<Vtuber> searchVTubers(String keyword) {
    if (keyword == null)
      keyword = "";

    ArrayList<Vtuber> vtubers = new ArrayList<>();
    ResultSet rows = UtilityFunction.searchVTubers(keyword.trim());
    if (rows == null)
      throw new IllegalStateException("Failed to search VTubers.");

    try {
      while (rows.next()) {
        int userId = rows.getInt("user_id");
        String username = rows.getString("username");
        String stageName = rows.getString("stage_name");
        String statusValue = rows.getString("talent_status");
        TalentStatus status = TalentStatus.valueOf(statusValue);
        Integer followerCount = rows.getInt("follower_count");
        Date debutDate = null;
        Integer managerId = null;

        Vtuber vtuber = new Vtuber(userId, username, stageName, status,
            debutDate, managerId, followerCount);
        vtubers.add(vtuber);
      }

      return vtubers;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to search VTubers.", e);
    }
  }

  public static ArrayList<Poll> getActivePolls() {
    User user = SessionContext.requireFan();
    ArrayList<Poll> polls = new ArrayList<>();
    ResultSet rows = FanFunction.getActivePolls(user.getUserId());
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

  public static ArrayList<PollOption> getPollOptions(int pollId) {
    SessionContext.requireFan();
    ArrayList<PollOption> options = new ArrayList<>();
    ResultSet rows = FanFunction.getPollOptions(pollId);
    if (rows == null)
      throw new IllegalStateException("Failed to load poll options.");

    try {
      while (rows.next()) {
        int optionId = rows.getInt("option_id");
        String optionText = rows.getString("option_text");

        PollOption option = new PollOption(optionId, optionText);
        options.add(option);
      }

      return options;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load poll options.", e);
    }
  }

  public static boolean voteInPoll(int pollId, int optionId) {
    User user = SessionContext.requireFan();

    if (FanFunction.hasVoted(user.getUserId(), pollId))
      return false;

    boolean res = FanFunction.voteInPoll(user.getUserId(), pollId, optionId);

    return res;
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
        TalentStatus status = TalentStatus.valueOf(statusValue);
        Date debutDate = rows.getDate("debut_date");
        Integer managerId = rows.getInt("managed_by");
        if (rows.wasNull())
          managerId = null;
        Integer followerCount = rows.getInt("follower_count");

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

  public static ArrayList<String> validateProfileInput(String username) {
    ArrayList<String> errors = new ArrayList<>();

    if (username == null || username.isBlank())
      errors.add("Username is required.");

    return errors;
  }

  public static boolean updateProfile(String username) {
    User user = SessionContext.requireFan();

    ArrayList<String> errors = validateProfileInput(username);
    if (errors.size() != 0)
      return false;

    boolean res = UserFunction.updateUsername(user.getUserId(), username);
    if (res)
      user.setUsername(username);
    return res;
  }
}
