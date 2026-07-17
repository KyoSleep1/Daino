package com.daino.app.application.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.DomainValidationException;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.PasswordPolicy;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRepository;

@Service
public class ProfileService {
    private final UserRepository users;
    private final PasswordEncoder passwords;

    public ProfileService(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    public ProfileView profile(long userId) {
        return toView(requireUser(userId));
    }

    @Transactional
    public ProfileView updateName(long userId, String name) {
        return toView(users.updateName(userId, FullName.of(name)));
    }

    @Transactional
    public void changePassword(long userId, String currentPassword, String newPassword,
            String confirmation) {
        UserAccount user = requireUser(userId);
        if (!passwords.matches(currentPassword == null ? "" : currentPassword, user.passwordHash())) {
            throw new DomainValidationException("La contraseña actual no es correcta.");
        }
        if (!newPassword.equals(confirmation)) {
            throw new DomainValidationException("Las contraseñas no coinciden.");
        }
        users.updatePasswordHash(userId, passwords.encode(PasswordPolicy.validate(newPassword)));
    }

    private UserAccount requireUser(long id) {
        return users.findById(id)
                .orElseThrow(() -> new DomainNotFoundException("El usuario no existe."));
    }

    private ProfileView toView(UserAccount user) {
        return new ProfileView(user.id(), user.name().value(), user.email().value(), user.role(),
                user.studentNumber() == null ? null : user.studentNumber().value(),
                user.facultyName(), user.term(), user.academicArea());
    }

    public record ProfileView(long id, String name, String email,
            com.daino.app.domain.user.UserRole role, String studentNumber, String faculty,
            Integer term, String academicArea) {
    }
}
