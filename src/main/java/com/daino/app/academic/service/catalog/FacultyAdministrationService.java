package com.daino.app.academic.service.catalog;

import com.daino.app.shared.domain.DomainAccessDeniedException;
import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.academic.domain.catalog.Faculty;
import com.daino.app.academic.domain.repository.FacultyRepository;
import com.daino.app.academic.domain.catalog.GroupGenerationPolicy;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyAdministrationService {

  private final FacultyRepository faculties;
  private final GroupGenerationPolicy groups = new GroupGenerationPolicy();

  public FacultyAdministrationService(FacultyRepository faculties) {
    this.faculties = faculties;
  }

  public List<Faculty> list(UserAccount actor) {
    requireAdministrator(actor);
    return faculties.findAll();
  }

  public Faculty details(long id, UserAccount actor) {
    requireAdministrator(actor);
    return requireFaculty(id);
  }

  @Transactional
  public Faculty create(String name, String acronym, UserAccount actor) {
    requireAdministrator(actor);
    return faculties.create(Faculty.create(name, acronym), groups.initialGroups());
  }

  @Transactional
  public Faculty update(long id, String name, String acronym, boolean active, UserAccount actor) {
    requireAdministrator(actor);
    Faculty updated = requireFaculty(id).update(name, acronym);
    updated = active ? updated.activate() : updated.deactivate();
    return faculties.save(updated);
  }

  private Faculty requireFaculty(long id) {
    return faculties.findById(id)
        .orElseThrow(() -> new DomainNotFoundException("La facultad no existe."));
  }

  private void requireAdministrator(UserAccount actor) {
    if (actor.role() != UserRole.ADMIN) {
      throw new DomainAccessDeniedException("Solo un administrador puede gestionar facultades.");
    }
  }
}
