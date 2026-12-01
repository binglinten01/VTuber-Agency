package com.vtuberagency.controller;

import java.util.ArrayList;
import java.util.Date;
import java.sql.Timestamp;
import com.vtuberagency.database.*;
import com.vtuberagency.model.*;
import com.vtuberagency.session.*;

public class ScheduleController {
  public static ArrayList<String> validateScheduleInput(String title, Date scheduledAt, String platform) {
    ArrayList<String> errors = new ArrayList<>();

    if (title == null || title.isBlank())
      errors.add("Title is required.");
    if (scheduledAt == null)
      errors.add("Scheduled time is required.");
    if (platform == null || platform.isBlank())
      errors.add("Platform is required.");

    return errors;
  }

  public static boolean addSchedule(String title, Date scheduledAt, String platform) {
    User user = SessionContext.requireVtuber();

    ArrayList<String> errors = validateScheduleInput(title, scheduledAt, platform);
    if (errors.size() != 0)
      return false;

    Timestamp dbTime = new Timestamp(scheduledAt.getTime());
    boolean res = VTuberFunction.addSchedule(user.getUserId(), title, dbTime, platform);

    return res;
  }

  public static boolean updateSchedule(int scheduleId, Date scheduledAt) {
    User user = SessionContext.requireVtuber();

    if (scheduledAt == null)
      return false;

    Timestamp dbTime = new Timestamp(scheduledAt.getTime());
    boolean res = VTuberFunction.updateSchedule(scheduleId, user.getUserId(), dbTime);

    return res;
  }

  public static boolean cancelSchedule(int scheduleId) {
    User user = SessionContext.requireVtuber();

    boolean res = VTuberFunction.cancelSchedule(scheduleId, user.getUserId());

    return res;
  }
}
