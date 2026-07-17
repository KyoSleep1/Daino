package com.daino.app.domain.academic;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository {
    List<Subject> findAll();

    Optional<Subject> findById(long id);

    Optional<Subject> findByCode(SubjectCode code);

    Subject save(Subject subject);

    void deleteById(long id);
}
