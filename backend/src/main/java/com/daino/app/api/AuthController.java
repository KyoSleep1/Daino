package com.daino.app.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.AuthResponse;
import com.daino.app.api.dto.UserDto;
import com.daino.app.domain.User;
import com.daino.app.store.DainoStore;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final DainoStore store;

    public AuthController(DainoStore store) {
        this.store = store;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return AuthResponse.from(store.login(request.correo(), request.password()));
    }

    @PostMapping("/register")
    public PendingRegistrationResponse register(@Valid @RequestBody RegisterRequest request) {
        User pending = store.startRegistration(request.nombre(), request.correo(), request.password(), request.confirmPassword());
        return new PendingRegistrationResponse(UserDto.from(pending), "pending_verification");
    }

    @PostMapping("/verify")
    public AuthResponse verify(@Valid @RequestBody VerifyRequest request) {
        return AuthResponse.from(store.verifyRegistration(request.correo(), request.code()));
    }

    @PostMapping("/recover-password")
    public UserDto recoverPassword(@Valid @RequestBody RecoverPasswordRequest request) {
        return UserDto.from(store.resetPassword(request.correo(), request.code(), request.password(), request.confirmPassword()));
    }

    public record LoginRequest(
            @NotBlank @Email String correo,
            @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank String nombre,
            @NotBlank @Email String correo,
            @NotBlank String password,
            @NotBlank String confirmPassword) {
    }

    public record VerifyRequest(
            @NotBlank @Email String correo,
            @NotBlank @Size(min = 5, max = 5) String code) {
    }

    public record RecoverPasswordRequest(
            @NotBlank @Email String correo,
            @NotBlank @Size(min = 5, max = 5) String code,
            @NotBlank String password,
            @NotBlank String confirmPassword) {
    }

    public record PendingRegistrationResponse(UserDto user, String status) {
    }
}
