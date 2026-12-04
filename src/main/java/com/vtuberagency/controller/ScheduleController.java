package com.vtuberagency.controller;

import java.util.ArrayList;
import java.sql.Timestamp;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class ScheduleController {
  public static ArrayList<Schedule> getSchedules(String stageName) {
    User user = SessionContext.getUser();
    if (user == null)
      throw new SecurityException("Please log in.");
    if (stageName == null || stageName.isBlank())
      throw new IllegalArgumentException("Stage name is required.");

    ResultSet rows = UtilityFunction.getAllVTubers();
    if (rows == null)
      throw new IllegalStateException("Failed to find VTuber.");

    Integer vtuberId = null;
    try {
      while (rows.next()) {
        String savedName = rows.getString("stage_name");
        if (stageName.trim().equals(savedName)) {
          if (vtuberId != null)
            throw new IllegalStateException("More than one VTuber has this stage name.");
          vtuberId = rows.getInt("user_id");
        }
      }
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to find VTuber.", e);
    }

    if (vtuberId == null)
      return new ArrayList<>();

    return getSchedules(vtuberId);
  }

  public static ArrayList<Schedule> getSchedules(int vtuberId) {
    User user = SessionContext.getUser();
    if (user == null)
      throw new SecurityException("Please log in.");

    ArrayList<Schedule> schedules = new ArrayList<>();
    ResultSet rows = VTuberFunction.getSchedulesByVTuber(vtuberId);
    if (rows == null)
      throw new IllegalStateException("Failed to load schedules.");

    try {
      while (rows.next()) {
        int scheduleId = rows.getInt("schedule_id");
        String title = rows.getString("title");
        Timestamp scheduledAt = rows.getTimestamp("scheduled_at");
        String platform = rows.getString("platform");

        Schedule schedule = new Schedule(scheduleId, vtuberId, title, scheduledAt, platform);
        schedules.add(schedule);
      }

      return schedules;
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to load schedules.", e);
    }
  }

  public static ArrayList<String> validateScheduleInput(String title, Timestamp scheduledAt, String platform) {
    ArrayList<String> errors = new ArrayList<>();

    if (title == null || title.isBlank())
      errors.add("Title is required.");
    if (scheduledAt == null)
      errors.add("Scheduled time is required.");
    if (platform == null || platform.isBlank())
      errors.add("Platform is required.");

    return errors;
  }

  public static boolean addSchedule(String title, Timestamp scheduledAt, String platform) {
    User user = SessionContext.requireVtuber();

    ArrayList<String> errors = validateScheduleInput(title, scheduledAt, platform);
    if (errors.size() != 0)
      return false;

    boolean res = VTuberFunction.addSchedule(user.getUserId(), title, scheduledAt, platform);

    return res;
  }

}
