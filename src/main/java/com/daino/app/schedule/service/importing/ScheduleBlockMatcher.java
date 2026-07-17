package com.daino.app.schedule.service.importing;

import com.daino.app.schedule.domain.repository.ScheduleImportRepository.OfferingCandidate;
import com.daino.app.schedule.service.importing.OfficialCalendarPdfParser.ParsedScheduleSlot;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class ScheduleBlockMatcher {

  public Match closest(ParsedScheduleSlot slot, List<OfferingCandidate> offerings) {
    String code = normalize(slot.subjectCode());
    String subject = normalize(slot.subjectName());
    for (OfferingCandidate offering : offerings) {
      if (!code.isBlank() && !normalize(offering.subjectCode()).isBlank()
          && code.equals(normalize(offering.subjectCode()))) {
        return new Match(offering.id(), 100.0);
      }
    }
    for (OfferingCandidate offering : offerings) {
      if (!subject.isBlank() && (normalize(offering.subjectName()).contains(subject)
          || subject.contains(normalize(offering.subjectName())))) {
        return new Match(offering.id(), 85.0);
      }
    }
    return new Match(null, null);
  }

  private String normalize(String value) {
    return ScheduleTextNormalizer.alphanumeric(value);
  }

  public record Match(Long offeringId, Double confidence) {

  }
}
