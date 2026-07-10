package com.daino.app.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.AuthResponse;
import com.daino.app.api.dto.UserDto;
import com.daino.app.domain.User;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final DainoDatabaseService store;

    public AuthController(DainoDatabaseService store) {
        this.store = store;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return AuthResponse.from(store.login(request.email(), request.password()));
    }

    @PostMapping("/register")
    public PendingRegistrationResponse register(@Valid @RequestBody RegisterRequest request) {
        User pending = store.startRegistration(request.name(), request.email(), request.password(), request.confirmPassword(), request.groupId());
        return new PendingRegistrationResponse(UserDto.from(pending), "pending_verification");
    }

    @PostMapping("/verify")
    public AuthResponse verify(@Valid @RequestBody VerifyRequest request) {
        return AuthResponse.from(store.verifyRegistration(request.email(), request.code()));
    }

    @PostMapping("/recover-password")
    public UserDto recoverPassword(@Valid @RequestBody RecoverPasswordRequest request) {
        return UserDto.from(store.resetPassword(request.email(), request.code(), request.password(), request.confirmPassword()));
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

    public record PendingRegistrationResponse(UserDto user, String status) {
    }
}
