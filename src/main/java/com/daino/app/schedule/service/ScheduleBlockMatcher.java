package com.daino.app.schedule.service;

import static com.daino.app.shared.validation.ValidationUtils.stripAccents;

import com.daino.app.academic.model.CourseOffering;
import com.daino.app.schedule.model.ScheduleSlot;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class ScheduleBlockMatcher {

  public Match closest(ScheduleSlot slot, List<CourseOffering> offerings) {
    String code = normalize(slot.getSubjectCode());
    String subject = normalize(slot.getSubjectName());
    for (CourseOffering offering : offerings) {
      if (!code.isBlank() && !normalize(offering.getSubjectCode()).isBlank()
          && code.equals(normalize(offering.getSubjectCode()))) {
        return new Match(offering.getId(), 100.0);
      }
    }
    for (CourseOffering offering : offerings) {
      if (!subject.isBlank() && (normalize(offering.getSubject()).contains(subject)
          || subject.contains(normalize(offering.getSubject())))) {
        return new Match(offering.getId(), 85.0);
      }
    }
    return new Match(null, null);
  }

  private String normalize(String value) {
    return stripAccents(value).replaceAll("[^a-z0-9]", "");
  }

  public record Match(Long offeringId, Double confidence) {

  }
}
