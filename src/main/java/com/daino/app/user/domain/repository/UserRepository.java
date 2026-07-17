package com.daino.app.user.domain.repository;

import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.identity.StudentNumber;
import java.util.Optional;

public interface UserRepository {

  Optional<UserAccount> findById(long id);

  Optional<UserAccount> findByEmail(InstitutionalEmail email);

  UserAccount createStudent(FullName name, InstitutionalEmail email, String passwordHash,
      StudentNumber studentNumber, long facultyId, long groupId);

  void updatePasswordHash(long userId, String passwordHash);

  UserAccount updateName(long userId, FullName name);
}
