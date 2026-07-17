package com.daino.app.calendar.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalTime;

public class UserNote {

  private final long id;
  private final long userId;
  private final String title;
  private final LocalDate date;
  @JsonFormat(pattern = "HH:mm")
  private final LocalTime time;
  private final String info;

  public UserNote(long id, long userId, String title, LocalDate date, LocalTime time, String info) {
    this.id = id;
    this.userId = userId;
    this.title = title;
    this.date = date;
    this.time = time;
    this.info = info;
  }

  public long getId() {
    return id;
  }

  public long getUserId() {
    return userId;
  }

  public String getTitle() {
    return title;
  }

  public LocalDate getDate() {
    return date;
  }

  public LocalTime getTime() {
    return time;
  }

  public String getInfo() {
    return info;
  }
}
