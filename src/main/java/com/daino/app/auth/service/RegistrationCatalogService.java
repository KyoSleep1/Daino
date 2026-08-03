package com.daino.app.auth.service;

import com.daino.app.academic.domain.repository.AcademicCatalogRepository;
import com.daino.app.academic.domain.catalog.Faculty;
import com.daino.app.academic.domain.repository.FacultyRepository;
import com.daino.app.academic.domain.catalog.StudentGroup;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RegistrationCatalogService {

  private final FacultyRepository faculties;
  private final AcademicCatalogRepository catalog;

  public RegistrationCatalogService(FacultyRepository faculties,
      AcademicCatalogRepository catalog) {
    this.faculties = faculties;
    this.catalog = catalog;
  }

  public List<Faculty> activeFaculties() {
    return faculties.findAll().stream().filter(Faculty::active).toList();
  }

  public List<StudentGroup> activeGroups() {
    return catalog.findGroups().stream().filter(StudentGroup::active).toList();
  }
}
