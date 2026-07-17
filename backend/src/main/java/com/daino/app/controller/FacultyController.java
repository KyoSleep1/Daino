package com.daino.app.controller;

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
import com.daino.app.model.Faculty;
import com.daino.app.model.StudentGroup;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.AcademicService;

@RestController @RequestMapping("/api/faculties")
public class FacultyController {
    private final AcademicService academicService; private final CurrentUser currentUser;
    public FacultyController(AcademicService academicService,CurrentUser currentUser){this.academicService=academicService;this.currentUser=currentUser;}
    @GetMapping public List<Faculty> faculties(){return academicService.faculties();}
    @GetMapping("/{facultyId}/groups") public List<StudentGroup> groups(@PathVariable long facultyId){return academicService.studentGroups(facultyId);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Faculty create(@Valid @RequestBody FacultyRequest request){currentUser.requireAdmin();return academicService.createFaculty(request.name(),request.acronym());}
    @PutMapping("/{id}") public Faculty update(@PathVariable long id,@RequestBody FacultyUpdateRequest request){currentUser.requireAdmin();return academicService.updateFaculty(id,request.name(),request.acronym(),request.active());}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable long id){currentUser.requireAdmin();academicService.deleteFaculty(id);}
    public record FacultyRequest(@NotBlank String name,@NotBlank String acronym) {}
    public record FacultyUpdateRequest(String name,String acronym,Boolean active) {}
}
