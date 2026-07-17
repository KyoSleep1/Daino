package com.daino.app.application.user;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.domain.DomainAccessDeniedException;
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.DomainValidationException;
import com.daino.app.domain.academic.FacultyRepository;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.PasswordPolicy;
import com.daino.app.domain.user.StudentNumber;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRepository;
import com.daino.app.domain.user.UserRole;

@Service
public class UserAdministrationService {
    private final UserAdministrationRepository administration;
    private final UserRepository users;
    private final FacultyRepository faculties;
    private final PasswordEncoder passwords;

    public UserAdministrationService(UserAdministrationRepository administration,
            UserRepository users, FacultyRepository faculties, PasswordEncoder passwords) {
        this.administration = administration;
        this.users = users;
        this.faculties = faculties;
        this.passwords = passwords;
    }

    public UserAdministrationRepository.UserPage list(UserAdministrationRepository.UserFilter filter,
            UserAccount actor) {
        requireAdministrator(actor);
        return administration.findPage(filter);
    }

    public UserAdministrationRepository.UserDetails details(long id, UserAccount actor) {
        requireAdministrator(actor);
        return administration.findDetails(id)
                .orElseThrow(() -> new DomainNotFoundException("El usuario no existe."));
    }

    @Transactional
    public long create(String name, String email, UserRole role, String password, Long facultyId,
            Long groupId, String academicArea, UserAccount actor) {
        requireAdministrator(actor);
        PasswordPolicy.validate(password);
        UserAdministrationRepository.UserData data = data(name, email, role, true,
                passwords.encode(password), facultyId, groupId, academicArea);
        return administration.create(data);
    }

    @Transactional
    public void update(long id, String name, String email, UserRole requestedRole, boolean active,
            String password, Long facultyId, Long groupId, String academicArea, UserAccount actor) {
        requireAdministrator(actor);
        preventSelfManagement(id, actor);
        UserAdministrationRepository.UserDetails current = details(id, actor);
        if (current.role() != requestedRole) {
            throw new DomainValidationException(
                    "No se puede cambiar el rol de un usuario existente.");
        }
        UserAccount account = users.findById(id)
                .orElseThrow(() -> new DomainNotFoundException("El usuario no existe."));
        boolean validatedActive = active ? account.activate().active() : account.deactivate().active();
        String hash = null;
        if (password != null && !password.isBlank()) {
            hash = passwords.encode(PasswordPolicy.validate(password));
        }
        administration.update(id, data(name, email, requestedRole, validatedActive, hash,
                facultyId, groupId, academicArea));
    }

    @Transactional
    public void delete(long id, UserAccount actor) {
        requireAdministrator(actor);
        preventSelfManagement(id, actor);
        details(id, actor);
        administration.delete(id);
    }

    public List<UserAdministrationRepository.CatalogOption> faculties(UserAccount actor) {
        requireAdministrator(actor);
        return administration.faculties();
    }

    public List<UserAdministrationRepository.GroupOption> groups(UserAccount actor) {
        requireAdministrator(actor);
        return administration.groups();
    }

    private UserAdministrationRepository.UserData data(String rawName, String rawEmail,
            UserRole role, boolean active, String passwordHash, Long facultyId, Long groupId,
            String academicArea) {
        FullName name = FullName.of(rawName);
        InstitutionalEmail email = InstitutionalEmail.of(rawEmail);
        StudentNumber studentNumber = null;
        if (role == UserRole.STUDENT) {
            studentNumber = StudentNumber.from(email);
            if (facultyId == null || groupId == null
                    || !faculties.groupBelongsToFaculty(groupId, facultyId)) {
                throw new DomainValidationException(
                        "El grupo debe pertenecer a la facultad seleccionada.");
            }
        }
        if (role == UserRole.TEACHER && (academicArea == null || academicArea.isBlank())) {
            throw new DomainValidationException("El área académica es obligatoria para profesores.");
        }
        return new UserAdministrationRepository.UserData(name, email, role, active, passwordHash,
                studentNumber, facultyId, groupId,
                academicArea == null ? "" : academicArea.strip());
    }

    private void preventSelfManagement(long id, UserAccount actor) {
        if (id == actor.id()) {
            throw new DomainAccessDeniedException(
                    "Tu propia cuenta solo se modifica desde Mi cuenta.");
        }
    }

    private void requireAdministrator(UserAccount actor) {
        if (actor.role() != UserRole.ADMIN) {
            throw new DomainAccessDeniedException("Solo un administrador puede gestionar usuarios.");
        }
    }
}
