package com.daino.app.application.teacher;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.domain.DomainAccessDeniedException;
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.Teacher;
import com.daino.app.domain.user.TeacherRepository;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRole;

@Service
public class TeacherApplicationService {
    private final TeacherRepository teachers;
    private final TeacherQueryRepository queries;

    public TeacherApplicationService(TeacherRepository teachers, TeacherQueryRepository queries) {
        this.teachers = teachers;
        this.queries = queries;
    }

    public TeacherQueryRepository.TeacherPage list(TeacherQueryRepository.TeacherFilter filter,
            UserAccount actor) {
        return queries.findPage(filter, actor);
    }

    public TeacherQueryRepository.TeacherDetails details(long id) {
        return queries.findDetails(id)
                .orElseThrow(() -> new DomainNotFoundException("El profesor no existe."));
    }

    public Teacher profileForEdit(long id, UserAccount actor) {
        requireOwnerOrAdministrator(id, actor);
        return requireTeacher(id);
    }

    @Transactional
    public Teacher updateProfile(long id, String name, String academicArea, String biography,
            String contact, UserAccount actor) {
        requireOwnerOrAdministrator(id, actor);
        Teacher updated = requireTeacher(id).updateProfile(FullName.of(name), academicArea,
                biography, contact);
        return teachers.saveProfile(updated);
    }

    @Transactional
    public void assignOffering(long teacherId, long offeringId, UserAccount actor) {
        requireAdministrator(actor);
        requireTeacher(teacherId);
        teachers.assignOffering(teacherId, offeringId);
    }

    public List<TeacherQueryRepository.FilterOption> faculties() {
        return queries.facultyOptions();
    }

    public List<TeacherQueryRepository.FilterOption> subjects() {
        return queries.subjectOptions();
    }

    public List<TeacherQueryRepository.OfferingOption> offerings() {
        return queries.offeringOptions();
    }

    private Teacher requireTeacher(long id) {
        return teachers.findById(id)
                .orElseThrow(() -> new DomainNotFoundException("El profesor no existe."));
    }

    private void requireOwnerOrAdministrator(long id, UserAccount actor) {
        if (actor.role() != UserRole.ADMIN
                && (actor.role() != UserRole.TEACHER || actor.id() != id)) {
            throw new DomainAccessDeniedException("No tienes permiso para editar este perfil.");
        }
    }

    private void requireAdministrator(UserAccount actor) {
        if (actor.role() != UserRole.ADMIN) {
            throw new DomainAccessDeniedException("Solo un administrador puede asignar ofertas académicas.");
        }
    }
}
