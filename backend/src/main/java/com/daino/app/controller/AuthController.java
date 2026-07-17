package com.daino.app.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.controller.dto.AuthResponse;
import com.daino.app.controller.dto.UserDto;
import com.daino.app.model.User;
import com.daino.app.security.CurrentUser;
import com.daino.app.security.JwtService;
import com.daino.app.service.AuthService;
import com.daino.app.service.UserService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService auth;
    private final UserService users;
    private final JwtService jwt;
    private final CurrentUser currentUser;

    public AuthController(AuthService auth, UserService users, JwtService jwt, CurrentUser currentUser) {
        this.auth = auth;
        this.users = users;
        this.jwt = jwt;
        this.currentUser = currentUser;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        User user = auth.login(request.email(), request.password());
        return AuthResponse.from(user, jwt.issue(user));
    }

    @PostMapping("/register")
    public PendingRegistrationResponse register(@Valid @RequestBody RegisterRequest request) {
        User pending = auth.startRegistration(request.name(), request.email(), request.password(), request.confirmPassword(), request.facultyId(), request.groupId());
        return new PendingRegistrationResponse(UserDto.from(pending), "pending_verification");
    }

    @PostMapping("/verify")
    public AuthResponse verify(@Valid @RequestBody VerifyRequest request) {
        User user = auth.verifyRegistration(request.email(), request.code());
        return AuthResponse.from(user, jwt.issue(user));
    }

    @GetMapping("/me")
    public AuthResponse me() {
        User user = users.authenticatedUser(currentUser.get().id());
        return AuthResponse.from(user, null);
    }

    @PostMapping("/recover-password")
    public UserDto recoverPassword(@Valid @RequestBody RecoverPasswordRequest request) {
        return UserDto.from(auth.resetPassword(request.email(), request.code(), request.password(), request.confirmPassword()));
    }

    @PostMapping("/recover-password/request")
    public RecoveryRequestedResponse requestPasswordRecovery(
            @Valid @RequestBody RecoveryEmailRequest request) {
        auth.startPasswordRecovery(request.email());
        return new RecoveryRequestedResponse(
                "Si el correo está registrado, recibirás un código para restablecer tu contraseña.");
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank String password,
            @NotBlank String confirmPassword,
            @NotNull Long facultyId,
            @NotNull Long groupId) {
    }

    public record VerifyRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 5, max = 5) String code) {
    }

    public record RecoverPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 5, max = 5) String code,
            @NotBlank String password,
            @NotBlank String confirmPassword) {
    }

    public record RecoveryEmailRequest(@NotBlank @Email String email) {
    }

    public record RecoveryRequestedResponse(String message) {
    }

    public record PendingRegistrationResponse(UserDto user, String status) {
    }
}
