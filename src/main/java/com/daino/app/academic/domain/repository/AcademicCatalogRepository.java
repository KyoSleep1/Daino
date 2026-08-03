package com.daino.app.academic.domain.repository;

import com.daino.app.academic.domain.catalog.AcademicPeriod;
import com.daino.app.academic.domain.catalog.StudentGroup;

import java.util.List;
import java.util.Optional;

public interface AcademicCatalogRepository {

  List<StudentGroup> findGroups();

  List<StudentGroup> findGroupsByFacultyId(long facultyId);

  Optional<StudentGroup> findGroupById(long id);

  List<AcademicPeriod> findPeriods();

  Optional<AcademicPeriod> findPeriodById(long id);
}
