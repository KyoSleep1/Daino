package com.daino.app.schedule.service.importing;

import java.text.Normalizer;
import java.util.Locale;

final class ScheduleTextNormalizer {

  private ScheduleTextNormalizer() {
  }

  static String alphanumeric(String value) {
    return withoutAccents(value).replaceAll("[^a-z0-9]", "");
  }

  static String withoutAccents(String value) {
    if (value == null) {
      return "";
    }
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT);
  }
}
