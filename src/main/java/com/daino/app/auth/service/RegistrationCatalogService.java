package com.daino.app.auth.service;

import com.daino.app.academic.domain.repository.AcademicCatalogRepository;
import com.daino.app.academic.domain.catalog.Faculty;
import com.daino.app.academic.domain.repository.FacultyRepository;
import com.daino.app.academic.domain.catalog.StudentGroup;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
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

  public List<GroupOption> activeGroups() {
    Map<String, StudentGroup> uniqueGroups = catalog.findGroups().stream()
        .filter(StudentGroup::active)
        .collect(Collectors.toMap(StudentGroup::group, Function.identity(),
            (first, duplicate) -> first));
    return uniqueGroups.values().stream()
        .sorted(Comparator.comparingInt(StudentGroup::term)
            .thenComparingInt(StudentGroup::section))
        .map(group -> new GroupOption(group.group(), group.term(), group.section()))
        .toList();
  }

  public record GroupOption(String label, int term, int section) {
  }
}
