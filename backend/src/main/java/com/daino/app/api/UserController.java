package com.daino.app.api;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.UserDto;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.Role;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/users")
public class UserController {

    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public UserController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<UserDto> users() {
        currentUser.requireAdmin();
        return store.users().stream().map(UserDto::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto createUser(@Valid @RequestBody CreateUserRequest request) {
        currentUser.requireAdmin();
        return UserDto.from(store.createUser(request.name(), request.email(), request.role()));
    }

    @PutMapping("/{id}")
    public UserDto updateUser(@PathVariable long id, @Valid @RequestBody UpdateUserRequest request) {
        var actor = currentUser.requireAdmin();
        if (actor.id() == id && request.role() != null && actor.role() != request.role()) {
            throw com.daino.app.common.ApiException.badRequest("No puedes cambiar tu propio rol.");
        }
        return UserDto.from(store.updateUser(id, request.name(), request.email(), request.role(), request.active()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable long id) {
        currentUser.requireAdmin();
        store.deleteUser(id);
    }

    @PatchMapping("/{id}/profile")
    public UserDto updateProfile(@PathVariable long id, @Valid @RequestBody ProfileRequest request) {
        currentUser.requireSelfOrAdmin(id);
        return UserDto.from(store.updateProfile(id, request.name(), request.email()));
    }

    @PatchMapping("/{id}/password")
    public UserDto changePassword(@PathVariable long id, @Valid @RequestBody PasswordRequest request) {
        currentUser.requireSelfOrAdmin(id);
        return UserDto.from(store.changePassword(id, request.currentPassword(), request.password(), request.confirmPassword()));
    }

    @PatchMapping("/{id}/group")
    public Enrollment updateStudentGroup(@PathVariable long id, @Valid @RequestBody StudentGroupRequest request) {
        currentUser.requireAdmin();
        return store.updateStudentGroup(id, request.groupId(), currentUser.get().id(), currentUser.get().role());
    }

    public record CreateUserRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotNull
            Role role) {
    }

    public record UpdateUserRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            Role role,
            Boolean active) {
    }

    public record ProfileRequest(
            @NotBlank String name,
            @NotBlank @Email String email) {
    }

    public record PasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank String password,
            @NotBlank String confirmPassword) {
    }

    public record StudentGroupRequest(
            @NotNull Long groupId) {
    }
}
