package com.vtuberagency.controller;

import java.util.ArrayList;
import java.sql.Timestamp;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class ScheduleController {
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
        // The query does not return a creator name or end time.
        String vtuberName = null;
        Timestamp endsAt = null;

        Schedule schedule = new Schedule(scheduleId, vtuberId, title, scheduledAt, platform,
            vtuberName, endsAt);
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

  public static boolean updateSchedule(int scheduleId, Timestamp scheduledAt) {
    User user = SessionContext.requireVtuber();

    if (scheduledAt == null)
      return false;

    boolean res = VTuberFunction.updateSchedule(scheduleId, user.getUserId(), scheduledAt);

    return res;
  }

  public static boolean deleteSchedule(int scheduleId) {
    User user = SessionContext.requireVtuber();

    boolean res = VTuberFunction.cancelSchedule(scheduleId, user.getUserId());

    return res;
  }
}
