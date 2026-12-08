package com.daino.app.notification.domain;

public final class NormalNotification extends AbstractNotification {

  public static final String TYPE = "general";

  public NormalNotification(String title, String message) {
    super(title, message);
  }

  @Override
  public String getType() {
    return TYPE;
  }
}
