package com.daino.app.notification.domain;

public final class UrgentNotification extends AbstractNotification {

  public static final String TYPE = "urgent";

  public UrgentNotification(String title, String message) {
    super(title, message);
  }

  @Override
  public String getType() {
    return TYPE;
  }
}
