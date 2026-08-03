package com.daino.app.academic.domain.repository;

import com.daino.app.academic.domain.subject.Subject;
import com.daino.app.academic.domain.subject.SubjectCode;
import java.util.List;
import java.util.Optional;

public interface SubjectRepository {

  List<Subject> findAll();

  Optional<Subject> findById(long id);

  Optional<Subject> findByCode(SubjectCode code);

  Subject save(Subject subject);

  void deleteById(long id);
}
