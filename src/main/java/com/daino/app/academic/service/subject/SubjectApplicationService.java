package com.daino.app.academic.service.subject;

import com.daino.app.academic.domain.repository.SubjectQueryRepository;
import com.daino.app.shared.domain.DomainAccessDeniedException;
import com.daino.app.shared.domain.DomainConflictException;
import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.academic.domain.subject.Subject;
import com.daino.app.academic.domain.subject.SubjectCode;
import com.daino.app.academic.domain.repository.SubjectRepository;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubjectApplicationService {

  private final SubjectRepository subjects;
  private final SubjectQueryRepository queries;

  public SubjectApplicationService(SubjectRepository subjects, SubjectQueryRepository queries) {
    this.subjects = subjects;
    this.queries = queries;
  }

  public SubjectQueryRepository.SubjectPage list(SubjectQueryRepository.SubjectFilter filter,
      UserAccount user) {
    return queries.findPage(filter, user);
  }

  public SubjectQueryRepository.SubjectDetails details(long id) {
    return queries.findDetails(id)
        .orElseThrow(() -> new DomainNotFoundException("La materia no existe."));
  }

  public java.util.List<SubjectQueryRepository.FacultyOption> faculties() {
    return queries.faculties();
  }

  public Subject subjectForEdit(long id, UserAccount actor) {
    requireAdministrator(actor);
    return requireSubject(id);
  }

  @Transactional
  public Subject create(String name, String code, int credits, String description,
      UserAccount actor) {
    requireAdministrator(actor);
    SubjectCode subjectCode = SubjectCode.of(code);
    if (subjects.findByCode(subjectCode).isPresent()) {
      throw new DomainConflictException("Ya existe una materia con ese código.");
    }
    return subjects.save(Subject.create(name, subjectCode, credits, description));
  }

  @Transactional
  public Subject update(long id, String name, String code, int credits, String description,
      boolean active, UserAccount actor) {
    requireAdministrator(actor);
    Subject current = requireSubject(id);
    SubjectCode subjectCode = SubjectCode.of(code);
    subjects.findByCode(subjectCode)
        .filter(existing -> existing.id() != id)
        .ifPresent(existing -> {
          throw new DomainConflictException("Ya existe una materia con ese código.");
        });
    Subject updated = current.update(name, subjectCode, credits, description);
    updated = active ? updated.activate() : updated.deactivate();
    return subjects.save(updated);
  }

  @Transactional
  public void delete(long id, UserAccount actor) {
    requireAdministrator(actor);
    subjects.deleteById(requireSubject(id).id());
  }

  private Subject requireSubject(long id) {
    return subjects.findById(id)
        .orElseThrow(() -> new DomainNotFoundException("La materia no existe."));
  }

  private void requireAdministrator(UserAccount actor) {
    if (actor.role() != UserRole.ADMIN) {
      throw new DomainAccessDeniedException("Solo un administrador puede modificar materias.");
    }
  }
}
