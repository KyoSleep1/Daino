package com.daino.app.notification.domain;

import com.daino.app.shared.domain.DomainValidationException;

public record NotificationContent(String title, String message, String type) {

  public NotificationContent {
    title = required(title, 100, "El título es obligatorio.");
    message = required(message, 1000, "El mensaje es obligatorio.");
    type = required(type, 35, "El tipo es obligatorio.");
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
