package com.daino.app.api;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.domain.Enrollment;
import com.daino.app.store.DainoStore;

@RestController
@RequestMapping("/api/students/{studentId}")
public class EnrollmentController {

    private final DainoStore store;

    public EnrollmentController(DainoStore store) {
        this.store = store;
    }

    @GetMapping("/enrollments")
    public List<Enrollment> enrollments(@PathVariable long studentId) {
        return store.enrollmentsForStudent(studentId);
    }

    @PutMapping("/subjects/{subjectId}/enrollment")
    public Enrollment saveEnrollment(@PathVariable long studentId, @PathVariable long subjectId,
            @Valid @RequestBody EnrollmentRequest request) {
        return store.saveEnrollment(studentId, subjectId, request.grupoId(), request.carrera());
    }

    @DeleteMapping("/subjects/{subjectId}/enrollment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEnrollment(@PathVariable long studentId, @PathVariable long subjectId) {
        store.deleteEnrollment(studentId, subjectId);
    }

    public record EnrollmentRequest(
            @NotNull Long grupoId,
            @NotBlank String carrera) {
    }
}
