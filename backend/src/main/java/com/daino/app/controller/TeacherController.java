package com.daino.app.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import com.daino.app.model.Role;
import com.daino.app.model.TeacherProfile;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.UserService;

@RestController @RequestMapping("/api/teachers")
public class TeacherController {
    private final UserService userService; private final CurrentUser currentUser;
    public TeacherController(UserService userService,CurrentUser currentUser){this.userService=userService;this.currentUser=currentUser;}
    @GetMapping public List<TeacherProfile> teachers(@RequestParam(required=false) String subject,@RequestParam(required=false) String faculty,@RequestParam(defaultValue="false") boolean mineOnly){var user=currentUser.get();return userService.filterTeachers(subject,faculty,mineOnly,user.role().name().equals("student")?user.id():null);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public TeacherProfile create(@Valid @RequestBody TeacherCreateRequest request) {
        currentUser.requireAdmin();
        var user = userService.createUser(request.name(), request.email(), Role.teacher, null, null, request.academy());
        return userService.teacher(user.getId());
    }
    @PutMapping("/{id}")
    public TeacherProfile update(@PathVariable long id, @Valid @RequestBody TeacherUpdateRequest request) {
        currentUser.requireAdmin();
        return userService.updateTeacher(id, request.name(), request.academy(), request.bio(), request.phone(), request.offeringIds());
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { currentUser.requireAdmin(); userService.deleteUser(id); }
    public record TeacherCreateRequest(@NotBlank String name, @NotBlank @Email String email, @NotBlank String academy) {}
    public record TeacherUpdateRequest(@NotBlank String name, @NotBlank String academy, String bio, String phone, List<Long> offeringIds) {}
}
