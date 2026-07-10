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
import com.daino.app.service.DainoDatabaseService;
import com.daino.app.security.CurrentUser;

@RestController
public class SubjectController {

    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public SubjectController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping("/subjects")
    public List<Subject> subjects(
            @RequestParam(required = false) String career,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            @RequestParam(required = false) Long studentId) {
        return store.filterSubjects(career, mineOnly, studentId);
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public Subject createSubject(@Valid @RequestBody SubjectRequest request) {
        currentUser.requireAdmin();
        return store.createSubject(request.name(), request.code(), request.career(), request.term(),
                request.credits(), request.description());
    }

    @PutMapping("/subjects/{id}")
    public Subject updateSubject(@PathVariable long id, @Valid @RequestBody SubjectUpdateRequest request) {
        currentUser.requireAdmin();
        return store.updateSubject(id, request.name(), request.code(), request.career(), request.term(),
                request.credits(), request.description());
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable long id) {
        currentUser.requireAdmin();
        store.deleteSubject(id);
    }

    @GetMapping("/groups")
    public List<CourseGroup> groups(@RequestParam(required = false) Long subjectId, @RequestParam(required = false) Long teacherId) {
        return store.groups().stream()
                .filter(group -> subjectId == null || group.subjectId() == subjectId)
                .filter(group -> teacherId == null || (group.teacherId() != null && group.teacherId().equals(teacherId)))
                .toList();
    }

    public record SubjectRequest(
            @NotBlank String name,
            @NotBlank String code,
            @NotBlank String career,
            Integer term,
            Integer credits,
            String description) {
    }

    public record SubjectUpdateRequest(
            String name,
            String code,
            String career,
            Integer term,
            Integer credits,
            String description) {
    }
}
