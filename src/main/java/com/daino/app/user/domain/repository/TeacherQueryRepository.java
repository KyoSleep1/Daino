package com.daino.app.user.domain.repository;

import com.daino.app.user.domain.account.UserAccount;
import java.util.List;
import java.util.Optional;

public interface TeacherQueryRepository {

  TeacherPage findPage(TeacherFilter filter, UserAccount user);

  Optional<TeacherDetails> findDetails(long teacherId);

  List<FilterOption> facultyOptions();

  List<FilterOption> subjectOptions();

  List<OfferingOption> offeringOptions();

  record TeacherFilter(String query, Long facultyId, Long subjectId, boolean mineOnly,
                       int page, int size) {

    public TeacherFilter {
      query = query == null ? "" : query.strip();
      page = Math.max(1, page);
      size = Math.min(Math.max(size, 1), 50);
    }
  }

  record TeacherListItem(long id, String name, String email, String academicArea,
                         boolean active, String subjects, long groupCount) {

  }

  record TeacherPage(List<TeacherListItem> items, long totalItems, int page, int size) {

    public int totalPages() {
      return Math.max(1, (int) Math.ceil((double) totalItems / size));
    }
  }

  record TeacherDetails(long id, String name, String email, String academicArea,
                        String biography, String contact, boolean active,
                        List<Assignment> assignments) {

  }

  record Assignment(long offeringId, String subject, String faculty, String group,
                    String period, int students) {

  }

  record FilterOption(long id, String label) {

  }

  record OfferingOption(long id, String label, long teacherId) {

  }
}
