package com.vtuberagency.model;

import com.vtuberagency.model.*;
import java.util.Date;

public class Vtuber extends User {
  private String stageName;
  private TalentStatus status;
  private Date debutDate;
  private Integer managedBy;
  private Integer followerCount;

  public Vtuber(int userId, String username) {
    super(userId, username);
  }

  public Vtuber(int userId, String username, String stageName, TalentStatus status, Date debutDate, Integer managedBy, Integer followerCount) {
    super(userId, username);
    this.stageName = stageName;
    this.status = status;
    this.debutDate = debutDate;
    this.managedBy = managedBy;
    this.followerCount = followerCount;
  }

  public UserRole getRole() {
    return UserRole.VTUBER;
  }

  public String getStageName() {
    return stageName;
  }

  public void setStageName(String stageName) {
    this.stageName = stageName;
  }

  public TalentStatus getStatus() {
    return status;
  }

  public Date getDebutDate() {
    return debutDate;
  }

  public Integer getManagerId() {
    return managedBy;
  }

  public Integer getFollowerCount() {
    return followerCount;
  }
}
