package com.daino.app.user.domain.repository;

import com.daino.app.user.domain.account.UserRole;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.identity.StudentNumber;
import java.util.List;
import java.util.Optional;

public interface UserAdministrationRepository {

  UserPage findPage(UserFilter filter);

  Optional<UserDetails> findDetails(long id);

  long create(UserData data);

  void update(long id, UserData data);

  void delete(long id);

  List<CatalogOption> faculties();

  List<GroupOption> groups();

  record UserFilter(String query, UserRole role, Boolean active, int page, int size) {

    public UserFilter {
      query = query == null ? "" : query.strip();
      page = Math.max(page, 1);
      size = Math.min(Math.max(size, 1), 50);
    }
  }

  record UserListItem(long id, String name, String email, UserRole role, boolean active,
                      String detail) {

  }

  record UserPage(List<UserListItem> items, long totalItems, int page, int size) {

    public int totalPages() {
      return Math.max(1, (int) Math.ceil((double) totalItems / size));
    }
  }

  record UserDetails(long id, String name, String email, UserRole role, boolean active,
                     Long facultyId, Long groupId, String academicArea) {

  }

  record UserData(FullName name, InstitutionalEmail email, UserRole role, boolean active,
                  String passwordHash, StudentNumber studentNumber, Long facultyId, Long groupId,
                  String academicArea) {

  }

  record CatalogOption(long id, String label) {

  }

  record GroupOption(long id, long facultyId, String label) {

  }
}
