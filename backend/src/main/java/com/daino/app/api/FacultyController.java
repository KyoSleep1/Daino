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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.domain.Faculty;
import com.daino.app.store.DainoStore;

@RestController
@RequestMapping("/api/faculties")
public class FacultyController {

    private final DainoStore store;

    public FacultyController(DainoStore store) {
        this.store = store;
    }

    @GetMapping
    public List<Faculty> faculties() {
        return store.faculties();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Faculty createFaculty(@Valid @RequestBody FacultyRequest request) {
        return store.createFaculty(request.nombre());
    }

    @PutMapping("/{id}")
    public Faculty updateFaculty(@PathVariable long id, @Valid @RequestBody FacultyRequest request) {
        return store.updateFaculty(id, request.nombre());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFaculty(@PathVariable long id) {
        store.deleteFaculty(id);
    }

    public record FacultyRequest(@NotBlank String nombre) {
    }
}
