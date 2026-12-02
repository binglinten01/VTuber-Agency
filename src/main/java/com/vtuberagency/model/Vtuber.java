package com.vtuberagency.model;

import com.vtuberagency.model.*;
import java.util.Date;

public class Vtuber extends User {
  private String stageName;
  private String bio;
  private TalentStatus status;
  private Date debutDate;
  private Integer managedBy;
  private Integer followerCount;

  public Vtuber(int userId, String username) {
    super(userId, username);
  }

  /** Creates a profile without a bio, for displays that do not use one. */
  public Vtuber(int userId, String username, String stageName, TalentStatus status, Date debutDate, Integer managedBy, Integer followerCount) {
    this(userId, username, stageName, null, status, debutDate, managedBy, followerCount);
  }

  public Vtuber(int userId, String username, String stageName, String bio, TalentStatus status, Date debutDate, Integer managedBy, Integer followerCount) {
    super(userId, username);
    this.stageName = stageName;
    this.bio = bio;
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

  public String getBio() {
    return bio;
  }

  public void setBio(String bio) {
    this.bio = bio;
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
