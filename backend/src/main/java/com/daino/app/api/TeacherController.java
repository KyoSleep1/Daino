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
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/teachers")
public class TeacherController {

    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public TeacherController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<TeacherProfile> teachers(
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String career,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            @RequestParam(required = false) Long studentId) {
        return store.filterTeachers(subject, career, mineOnly, studentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherProfile createTeacher(@Valid @RequestBody TeacherRequest request) {
        currentUser.requireAdmin();
        return store.createTeacher(request.name(), request.email(), request.academy());
    }

    @PutMapping("/{id}")
    public TeacherProfile updateTeacher(@PathVariable long id, @Valid @RequestBody TeacherUpdateRequest request) {
        currentUser.requireSelfOrAdmin(id);
        return store.updateTeacher(id, request.name(), request.email(), request.academy(), request.bio(), request.phone());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacher(@PathVariable long id) {
        currentUser.requireAdmin();
        store.deleteUser(id);
    }

    public record TeacherRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank String academy) {
    }

    public record TeacherUpdateRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank String academy,
            String bio,
            String phone) {
    }
}
