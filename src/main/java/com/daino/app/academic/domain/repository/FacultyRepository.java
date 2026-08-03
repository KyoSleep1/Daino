package com.daino.app.academic.domain.repository;

import com.daino.app.academic.domain.catalog.Faculty;
import com.daino.app.academic.domain.catalog.GroupGenerationPolicy.GroupCoordinates;
import java.util.List;
import java.util.Optional;

public interface FacultyRepository {

  List<Faculty> findAll();

  Optional<Faculty> findById(long id);

  Faculty create(Faculty faculty, List<GroupCoordinates> groups);

  Faculty save(Faculty faculty);

  boolean groupBelongsToFaculty(long groupId, long facultyId);
}
