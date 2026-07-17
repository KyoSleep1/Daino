package com.daino.app.notification.model;

import java.time.LocalDate;

public class NotificationItem {

  private final long id;
  private final String type;
  private final String sender;
  private final String subject;
  private final String preview;
  private final String time;
  private final boolean read;
  private final LocalDate date;

  public NotificationItem(long id, String type, String sender, String subject, String preview,
      String time,
      boolean read, LocalDate date) {
    this.id = id;
    this.type = type;
    this.sender = sender;
    this.subject = subject;
    this.preview = preview;
    this.time = time;
    this.read = read;
    this.date = date;
  }

  public NotificationItem withRead(boolean read) {
    return new NotificationItem(id, type, sender, subject, preview, time, read, date);
  }

  public long getId() {
    return id;
  }

  public String getType() {
    return type;
  }

  public String getSender() {
    return sender;
  }

  public String getSubject() {
    return subject;
  }

  public String getPreview() {
    return preview;
  }

  public String getTime() {
    return time;
  }

  public boolean isRead() {
    return read;
  }

  public LocalDate getDate() {
    return date;
  }
}
