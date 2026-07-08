package com.daino.app.api;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.domain.CourseGroup;
import com.daino.app.domain.Subject;
import com.daino.app.store.DainoStore;

@RestController
public class SubjectController {

    private final DainoStore store;

    public SubjectController(DainoStore store) {
        this.store = store;
    }

    @GetMapping("/api/subjects")
    public List<Subject> subjects(
            @RequestParam(required = false) String carrera,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            @RequestParam(required = false) Long alumnoId) {
        return store.filterSubjects(carrera, mineOnly, alumnoId);
    }

    @PostMapping("/api/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public Subject createSubject(@Valid @RequestBody SubjectRequest request) {
        return store.createSubject(request.nombre(), request.clave(), request.carrera(), request.cuatrimestre(),
                request.creditos(), request.descripcion());
    }

    @PutMapping("/api/subjects/{id}")
    public Subject updateSubject(@PathVariable long id, @Valid @RequestBody SubjectUpdateRequest request) {
        return store.updateSubject(id, request.nombre(), request.clave(), request.carrera(), request.cuatrimestre(),
                request.creditos(), request.descripcion());
    }

    @DeleteMapping("/api/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable long id) {
        store.deleteSubject(id);
    }

    @GetMapping("/api/groups")
    public List<CourseGroup> groups(@RequestParam(required = false) Long materiaId, @RequestParam(required = false) Long profesorId) {
        return store.groups().stream()
                .filter(group -> materiaId == null || group.materiaId() == materiaId)
                .filter(group -> profesorId == null || (group.profesorId() != null && group.profesorId().equals(profesorId)))
                .toList();
    }

    public record SubjectRequest(
            @NotBlank String nombre,
            @NotBlank String clave,
            @NotBlank String carrera,
            Integer cuatrimestre,
            Integer creditos,
            String descripcion) {
    }

    public record SubjectUpdateRequest(
            String nombre,
            String clave,
            String carrera,
            Integer cuatrimestre,
            Integer creditos,
            String descripcion) {
    }
}
