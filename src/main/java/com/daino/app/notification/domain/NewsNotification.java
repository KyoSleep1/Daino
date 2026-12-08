package com.daino.app.notification.domain;

public final class NewsNotification extends AbstractNotification {

  public static final String TYPE = "academic";

  public NewsNotification(String title, String message) {
    super(title, message);
  }

  @Override
  public String getType() {
    return TYPE;
  }
}
