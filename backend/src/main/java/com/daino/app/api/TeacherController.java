package com.daino.app.api;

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
import com.daino.app.domain.Role;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController @RequestMapping("/teachers")
public class TeacherController {
    private final DainoDatabaseService store; private final CurrentUser currentUser;
    public TeacherController(DainoDatabaseService store,CurrentUser currentUser){this.store=store;this.currentUser=currentUser;}
    @GetMapping public List<TeacherProfile> teachers(@RequestParam(required=false) String subject,@RequestParam(required=false) String faculty,@RequestParam(defaultValue="false") boolean mineOnly){var user=currentUser.get();return store.filterTeachers(subject,faculty,mineOnly,user.role().name().equals("student")?user.id():null);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public TeacherProfile create(@Valid @RequestBody TeacherCreateRequest request) {
        currentUser.requireAdmin();
        var user = store.createUser(request.name(), request.email(), Role.teacher, null, null, request.academy());
        return store.teacher(user.id());
    }
    @PutMapping("/{id}")
    public TeacherProfile update(@PathVariable long id, @Valid @RequestBody TeacherUpdateRequest request) {
        currentUser.requireAdmin();
        return store.updateTeacher(id, request.name(), request.academy(), request.bio(), request.phone(), request.offeringIds());
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { currentUser.requireAdmin(); store.deleteUser(id); }
    public record TeacherCreateRequest(@NotBlank String name, @NotBlank @Email String email, @NotBlank String academy) {}
    public record TeacherUpdateRequest(@NotBlank String name, @NotBlank String academy, String bio, String phone, List<Long> offeringIds) {}
}
