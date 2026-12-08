package com.daino.app.notification.domain;

import com.daino.app.shared.domain.DomainValidationException;

public abstract class AbstractNotification {

  private final String title;
  private final String message;

  protected AbstractNotification(String title, String message) {
    this.title = required(title, 100, "El título es obligatorio.");
    this.message = required(message, 1000, "El mensaje es obligatorio.");
  }

  public static AbstractNotification create(String type, String title, String message) {
    String cleanType = type == null ? "" : type.strip().toLowerCase();
    return switch (cleanType) {
      case NewsNotification.TYPE -> new NewsNotification(title, message);
      case NormalNotification.TYPE -> new NormalNotification(title, message);
      case UrgentNotification.TYPE -> new UrgentNotification(title, message);
      default -> throw new DomainValidationException("El tipo de notificación no es válido.");
    };
  }

  public abstract String getType();

  public final String title() {
    return title;
  }

  public final String message() {
    return message;
  }

  public final String preview() {
    return message.length() > 120 ? message.substring(0, 120) + "…" : message;
  }

  private static String required(String value, int max, String message) {
    if (value == null || value.isBlank()) {
      throw new DomainValidationException(message);
    }
    String clean = value.strip();
    if (clean.length() > max) {
      throw new DomainValidationException(message);
    }
    return clean;
  }
}
