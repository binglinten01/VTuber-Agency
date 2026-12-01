package com.vtuberagency.model;

import com.vtuberagency.model.*;
import java.util.Date;

public class Manager extends User {
  private Date hireDate;
  private Double salary;
  private Integer numberOfTalents;

  public Manager(int userId, String username) {
    super(userId, username);
  }

  public Manager(int userId, String username, Date hireDate, Double salary, Integer numberOfTalents) {
    super(userId, username);
    this.hireDate = hireDate;
    this.salary = salary;
    this.numberOfTalents = numberOfTalents;
  }

  public UserRole getRole() {
    return UserRole.MANAGER;
  }

  public Date getHireDate() {
    return hireDate;
  }

  public Double getSalary() {
    return salary;
  }

  public Integer getNumberOfTalents() {
    return numberOfTalents;
  }
}
