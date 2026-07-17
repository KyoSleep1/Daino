package com.daino.app.domain.academic;

import java.util.List;
import java.util.Optional;

import com.daino.app.domain.academic.GroupGenerationPolicy.GroupCoordinates;

public interface FacultyRepository {
    List<Faculty> findAll();
    Optional<Faculty> findById(long id);
    Faculty create(Faculty faculty, List<GroupCoordinates> groups);
    Faculty save(Faculty faculty);
    boolean groupBelongsToFaculty(long groupId, long facultyId);
}
