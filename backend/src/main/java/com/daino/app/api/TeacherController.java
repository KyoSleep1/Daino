package com.daino.app.api;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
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

import com.daino.app.domain.TeacherProfile;
import com.daino.app.store.DainoStore;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final DainoStore store;

    public TeacherController(DainoStore store) {
        this.store = store;
    }

    @GetMapping
    public List<TeacherProfile> teachers(
            @RequestParam(required = false) String materia,
            @RequestParam(required = false) String carrera,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            @RequestParam(required = false) Long alumnoId) {
        return store.filterTeachers(materia, carrera, mineOnly, alumnoId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherProfile createTeacher(@Valid @RequestBody TeacherRequest request) {
        return store.createTeacher(request.nombre(), request.correo(), request.academia());
    }

    @PutMapping("/{id}")
    public TeacherProfile updateTeacher(@PathVariable long id, @Valid @RequestBody TeacherUpdateRequest request) {
        return store.updateTeacher(id, request.nombre(), request.correo(), request.academia(), request.bio(), request.tel());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacher(@PathVariable long id) {
        store.deleteUser(id);
    }

    public record TeacherRequest(
            @NotBlank String nombre,
            @NotBlank @Email String correo,
            @NotBlank String academia) {
    }

    public record TeacherUpdateRequest(
            @NotBlank String nombre,
            @NotBlank @Email String correo,
            @NotBlank String academia,
            String bio,
            String tel) {
    }
}
