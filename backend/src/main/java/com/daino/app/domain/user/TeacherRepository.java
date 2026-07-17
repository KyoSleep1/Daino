package com.daino.app.domain.user;

import java.util.Optional;

public interface TeacherRepository {
    Optional<Teacher> findById(long userId);

    Teacher saveProfile(Teacher teacher);

    void assignOffering(long teacherId, long offeringId);
}
