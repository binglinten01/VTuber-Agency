package com.vtuberagency.model;

import java.sql.Timestamp;

public class Schedule {
  private int scheduleId;
  private int vtuberId;
  private String title;
  private Timestamp scheduledAt;
  private String platform;
  private String vtuberName;
  private Timestamp endsAt;

  public Schedule(int scheduleId, int vtuberId, String title, Timestamp scheduledAt, String platform) {
    this(scheduleId, vtuberId, title, scheduledAt, platform, null, null);
  }

  /** Shared stream data; creator name and end time may be absent. Timestamps represent instants. */
  public Schedule(int scheduleId, int vtuberId, String title, Timestamp scheduledAt, String platform,
      String vtuberName, Timestamp endsAt) {
    this.scheduleId = scheduleId;
    this.vtuberId = vtuberId;
    this.title = title;
    this.scheduledAt = scheduledAt;
    this.platform = platform;
    this.vtuberName = vtuberName;
    this.endsAt = endsAt;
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

  public String getVtuberName() {
    return vtuberName;
  }

  public Timestamp getEndsAt() {
    return endsAt;
  }

}
