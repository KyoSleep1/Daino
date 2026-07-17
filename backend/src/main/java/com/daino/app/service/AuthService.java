package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.ValidationUtils.validateStrongPassword;
import static com.daino.app.service.ValidationUtils.validateVerificationCode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.application.auth.AuthenticationRepository;
import com.daino.app.application.auth.AuthenticationRepository.PendingRegistration;
import com.daino.app.application.auth.AuthenticationRepository.RecoveryRequest;
import com.daino.app.controller.exception.ApiException;
import com.daino.app.domain.DomainException;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.StudentNumber;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRepository;
import com.daino.app.model.Faculty;
import com.daino.app.model.Role;
import com.daino.app.model.StudentGroup;
import com.daino.app.model.User;

@Service
public class AuthService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationRepository authentication;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AcademicService academic;
    private final SettingsService settings;
    private final VerificationCodeNotifier notifier;
    private final Duration codeValidity;
    private final SecureRandom random = new SecureRandom();

    public AuthService(AuthenticationRepository authentication, UserRepository users,
            PasswordEncoder passwords, AcademicService academic, SettingsService settings,
            VerificationCodeNotifier notifier,
            @Value("${daino.auth.code-validity:15m}") Duration codeValidity) {
        this.authentication = authentication;
        this.users = users;
        this.passwords = passwords;
        this.academic = academic;
        this.settings = settings;
        this.notifier = notifier;
        this.codeValidity = codeValidity;
    }

    public User login(String rawEmail, String password) {
        InstitutionalEmail email = institutionalEmail(rawEmail);
        UserAccount user = users.findByEmail(email)
                .orElseThrow(() -> ApiException.badRequest("Correo o contraseña incorrectos."));
        if (!user.active() || !passwords.matches(
                requireText(password, "Escribe tu contraseña."), user.passwordHash())) {
            throw ApiException.badRequest("Correo o contraseña incorrectos.");
        }
        return toLegacyUser(user);
    }

    @Transactional
    public User startRegistration(String rawName, String rawEmail, String password,
            String confirmPassword, long facultyId, long groupId) {
        if (!settings.registrationEnabled()) {
            throw ApiException.forbidden("El autoregistro de alumnos está desactivado temporalmente.");
        }
        FullName name = fullName(rawName);
        validateStrongPassword(password);
        if (!password.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        InstitutionalEmail email = institutionalEmail(rawEmail);
        StudentNumber studentNumber = studentNumber(email);
        LocalDateTime now = LocalDateTime.now();
        authentication.deleteExpiredRegistration(email, now);
        if (users.findByEmail(email).isPresent() || authentication.hasPendingRegistration(email)) {
            throw ApiException.conflict("Ya existe una cuenta o registro pendiente con ese correo.");
        }
        StudentGroup group = academic.requireStudentGroup(groupId);
        if (group.getFacultyId() != facultyId) {
            throw ApiException.badRequest("El grupo no pertenece a la carrera seleccionada.");
        }
        Faculty faculty = academic.requireFaculty(facultyId);
        String code = generateCode();
        authentication.savePendingRegistration(new PendingRegistration(name, email,
                passwords.encode(password), studentNumber, facultyId, groupId, code,
                now.plus(codeValidity)));
        notifier.sendRegistrationCode(email.value(), code, codeValidity);
        return new User(0, name.value(), email.value(), "", Role.student, studentNumber.value(),
                faculty.getName(), group.getTerm(), null, true);
    }

    @Transactional
    public User verifyRegistration(String rawEmail, String rawCode) {
        InstitutionalEmail email = institutionalEmail(rawEmail);
        studentNumber(email);
        String code = requireValidCode(rawCode);
        PendingRegistration pending = authentication.findPendingRegistration(email)
                .orElseThrow(() -> invalidCode());
        if (!codesMatch(code, pending.verificationCode())
                || !pending.expiresAt().isAfter(LocalDateTime.now())) {
            throw invalidCode();
        }
        if (!authentication.consumePendingRegistration(email, code, LocalDateTime.now())) {
            throw invalidCode();
        }
        try {
            return toLegacyUser(users.createStudent(pending.name(), pending.email(), pending.passwordHash(),
                    pending.studentNumber(), pending.facultyId(), pending.groupId()));
        } catch (DomainException exception) {
            throw ApiException.conflict(exception.getMessage());
        }
    }

    @Transactional
    public void startPasswordRecovery(String rawEmail) {
        InstitutionalEmail email = institutionalEmail(rawEmail);
        users.findByEmail(email).filter(UserAccount::active).ifPresent(user -> {
            LocalDateTime now = LocalDateTime.now();
            authentication.invalidateRecoveryRequests(user.id(), now);
            String code = generateCode();
            authentication.saveRecoveryRequest(user.id(), code, now.plus(codeValidity));
            try {
                notifier.sendPasswordRecoveryCode(email.value(), code, codeValidity);
            } catch (RuntimeException ex) {
                LOGGER.error("Password recovery delivery failed for a submitted address", ex);
            }
        });
    }

    @Transactional
    public User resetPassword(String rawEmail, String rawCode, String newPassword, String confirmPassword) {
        InstitutionalEmail email = institutionalEmail(rawEmail);
        String code = requireValidCode(rawCode);
        validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        RecoveryRequest request = authentication.findActiveRecovery(email)
                .orElseThrow(() -> invalidCode());
        if (!codesMatch(code, request.verificationCode())
                || !request.expiresAt().isAfter(LocalDateTime.now())) {
            throw invalidCode();
        }
        LocalDateTime now = LocalDateTime.now();
        if (!authentication.consumeRecovery(request.id(), code, now)) {
            throw invalidCode();
        }
        users.updatePasswordHash(request.userId(), passwords.encode(newPassword));
        return users.findById(request.userId()).map(this::toLegacyUser)
                .orElseThrow(() -> ApiException.badRequest("El usuario no existe."));
    }

    private StudentNumber studentNumber(InstitutionalEmail email) {
        try {
            return StudentNumber.from(email);
        } catch (DomainException exception) {
            throw ApiException.badRequest(
                    "Para alumnos, el correo debe usar una matrícula numérica antes de @upsin.edu.mx.");
        }
    }

    private String requireValidCode(String rawCode) {
        validateVerificationCode(rawCode);
        return rawCode.strip();
    }

    private String generateCode() {
        return "%05d".formatted(random.nextInt(100_000));
    }

    private boolean codesMatch(String submitted, String stored) {
        return MessageDigest.isEqual(submitted.getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8));
    }

    private ApiException invalidCode() {
        return ApiException.badRequest("El código no es válido o ya expiró.");
    }

    private InstitutionalEmail institutionalEmail(String rawEmail) {
        try {
            return InstitutionalEmail.of(rawEmail);
        } catch (DomainException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }

    private FullName fullName(String rawName) {
        try {
            return FullName.of(rawName);
        } catch (DomainException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }

    private User toLegacyUser(UserAccount user) {
        return new User(user.id(), user.name().value(), user.email().value(), user.passwordHash(),
                Role.valueOf(user.role().name().toLowerCase()),
                user.studentNumber() == null ? null : user.studentNumber().value(),
                user.facultyName(), user.term(), user.academicArea(), user.active());
    }
}
