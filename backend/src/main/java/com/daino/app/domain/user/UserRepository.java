package com.daino.app.domain.user;

import java.util.Optional;

public interface UserRepository {
    Optional<UserAccount> findById(long id);

    Optional<UserAccount> findByEmail(InstitutionalEmail email);

    UserAccount createStudent(FullName name, InstitutionalEmail email, String passwordHash,
            StudentNumber studentNumber, long facultyId, long groupId);

    void updatePasswordHash(long userId, String passwordHash);

    UserAccount updateName(long userId, FullName name);
}
