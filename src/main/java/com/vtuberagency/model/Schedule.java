package com.vtuberagency.model;

import java.sql.Timestamp;

public class Schedule {
  private int scheduleId;
  private int vtuberId;
  private String title;
  private Timestamp scheduledAt;
  private String platform;

  public Schedule(int scheduleId, int vtuberId, String title, Timestamp scheduledAt, String platform) {
    this.scheduleId = scheduleId;
    this.vtuberId = vtuberId;
    this.title = title;
    this.scheduledAt = scheduledAt;
    this.platform = platform;
  }

  public int getScheduleId() {
    return scheduleId;
  }

  public int getVtuberId() {
    return vtuberId;
  }

  public String getTitle() {
    return title;
  }

  public Timestamp getScheduledAt() {
    return scheduledAt;
  }

  public String getPlatform() {
    return platform;
  }

}
