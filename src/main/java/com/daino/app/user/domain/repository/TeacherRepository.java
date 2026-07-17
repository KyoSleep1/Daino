package com.daino.app.user.domain.repository;

import com.daino.app.user.domain.account.Teacher;
import java.util.Optional;

public interface TeacherRepository {

  Optional<Teacher> findById(long userId);

  Teacher saveProfile(Teacher teacher);

  void assignOffering(long teacherId, long offeringId);
}
