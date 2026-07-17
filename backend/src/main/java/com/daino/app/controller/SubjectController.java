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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.daino.app.model.CourseOffering;
import com.daino.app.model.Subject;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.AcademicService;

@RestController
public class SubjectController {
    private final AcademicService academicService; private final CurrentUser currentUser;
    public SubjectController(AcademicService academicService,CurrentUser currentUser){this.academicService=academicService;this.currentUser=currentUser;}
    @GetMapping("/api/subjects") public List<Subject> subjects(){return academicService.subjects();}
    @PostMapping("/api/subjects") @ResponseStatus(HttpStatus.CREATED) public Subject createSubject(@Valid @RequestBody SubjectRequest request){currentUser.requireAdmin();return academicService.createSubject(request.name(),request.code(),request.credits(),request.description());}
    @PutMapping("/api/subjects/{id}") public Subject updateSubject(@PathVariable long id,@RequestBody SubjectUpdateRequest request){currentUser.requireAdmin();return academicService.updateSubject(id,request.name(),request.code(),request.credits(),request.description(),request.active());}
    @DeleteMapping("/api/subjects/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteSubject(@PathVariable long id){currentUser.requireAdmin();academicService.deleteSubject(id);}
    @GetMapping("/course-offerings") public List<CourseOffering> offerings(@RequestParam(required=false) Long facultyId,@RequestParam(required=false) Long groupId,@RequestParam(required=false) Long periodId,@RequestParam(required=false) Long subjectId,@RequestParam(required=false) Long teacherId){var user=currentUser.get();return academicService.courseOfferings(user.role(),user.id(),facultyId,groupId,periodId,subjectId,teacherId);}
    @PostMapping("/course-offerings") @ResponseStatus(HttpStatus.CREATED) public CourseOffering createOffering(@Valid @RequestBody OfferingRequest request){currentUser.requireAdmin();return academicService.createCourseOffering(request.facultyId(),request.groupId(),request.periodId(),request.subjectId(),request.teacherId());}
    @PutMapping("/course-offerings/{id}") public CourseOffering updateOffering(@PathVariable long id,@Valid @RequestBody OfferingRequest request){currentUser.requireAdmin();return academicService.updateCourseOffering(id,request.facultyId(),request.groupId(),request.periodId(),request.subjectId(),request.teacherId(),request.active());}
    @DeleteMapping("/course-offerings/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteOffering(@PathVariable long id){currentUser.requireAdmin();academicService.deleteCourseOffering(id);}
    public record SubjectRequest(@NotBlank String name,String code,Integer credits,String description) {}
    public record SubjectUpdateRequest(String name,String code,Integer credits,String description,Boolean active) {}
    public record OfferingRequest(long facultyId,long groupId,long periodId,long subjectId,long teacherId,Boolean active) {}
}
