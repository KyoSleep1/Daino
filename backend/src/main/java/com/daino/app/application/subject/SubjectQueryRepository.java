package com.daino.app.application.subject;

import java.util.List;
import java.util.Optional;

import com.daino.app.domain.user.UserAccount;

public interface SubjectQueryRepository {
    SubjectPage findPage(SubjectFilter filter, UserAccount user);

    Optional<SubjectDetails> findDetails(long subjectId);

    List<FacultyOption> faculties();

    record SubjectFilter(String query, Long facultyId, boolean mineOnly, int page, int size) {
        public SubjectFilter {
            query = query == null ? "" : query.strip();
            page = Math.max(page, 1);
            size = Math.min(Math.max(size, 1), 50);
        }
    }

    record SubjectListItem(long id, String name, String code, int credits, String description,
            boolean active, long offeringCount) {
    }

    record SubjectPage(List<SubjectListItem> items, long totalItems, int page, int size) {
        public int totalPages() {
            return Math.max(1, (int) Math.ceil((double) totalItems / size));
        }
    }

    record SubjectDetails(long id, String name, String code, int credits, String description,
            boolean active, List<OfferingDetails> offerings) {
    }

    record OfferingDetails(long id, String faculty, String group, String period, String teacher,
            boolean active) {
    }

    record FacultyOption(long id, String name, String acronym) {
    }
}
