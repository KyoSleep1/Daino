package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.normalizeName;
import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.ValidationUtils.validateFullName;
import static com.daino.app.service.ValidationUtils.validateInstitutionalEmail;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.model.Faculty;
import com.daino.app.model.Role;
import com.daino.app.model.StudentGroup;
import com.daino.app.model.User;

@Service
public class AuthService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);

    private final JdbcTemplate jdbc;
    private final UserService users;
    private final AcademicService academic;
    private final SettingsService settings;
    private final VerificationCodeNotifier notifier;
    private final Duration codeValidity;
    private final SecureRandom random = new SecureRandom();

    public AuthService(JdbcTemplate jdbc, UserService users, AcademicService academic,
            SettingsService settings, VerificationCodeNotifier notifier,
            @Value("${daino.auth.code-validity:15m}") Duration codeValidity) {
        this.jdbc = jdbc;
        this.users = users;
        this.academic = academic;
        this.settings = settings;
        this.notifier = notifier;
        this.codeValidity = codeValidity;
    }

    public User login(String rawEmail, String password) {
        String email = validateInstitutionalEmail(rawEmail);
        User user = users.findUserByEmail(email)
                .orElseThrow(() -> ApiException.badRequest("Correo o contraseña incorrectos."));
        if (!user.isActive()
                || !users.passwordMatches(requireText(password, "Escribe tu contraseña."), user.getPassword())) {
            throw ApiException.badRequest("Correo o contraseña incorrectos.");
        }
        return user;
    }

    @Transactional
    public User startRegistration(String rawName, String rawEmail, String password,
            String confirmPassword, long facultyId, long groupId) {
        if (!settings.registrationEnabled()) {
            throw ApiException.forbidden("El autoregistro de alumnos está desactivado temporalmente.");
        }
        validateFullName(rawName);
        validateStrongPassword(password);
        if (!password.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        String email = validateStudentEmail(rawEmail);
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("DELETE FROM pending_registration WHERE email = ? AND expires_at <= ?", email, now);
        Long pending = jdbc.queryForObject("SELECT COUNT(*) FROM pending_registration WHERE email = ?",
                Long.class, email);
        if (users.findUserByEmail(email).isPresent() || pending != null && pending > 0) {
            throw ApiException.conflict("Ya existe una cuenta o registro pendiente con ese correo.");
        }
        String studentNumber = email.substring(0, email.indexOf('@'));
        StudentGroup group = academic.requireStudentGroup(groupId);
        if (group.getFacultyId() != facultyId) {
            throw ApiException.badRequest("El grupo no pertenece a la carrera seleccionada.");
        }
        Faculty faculty = academic.requireFaculty(facultyId);
        String code = generateCode();
        jdbc.update("""
                INSERT INTO pending_registration
                    (full_name, email, password_hash, student_number, faculty_id, student_group_id,
                     verification_code, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, normalizeName(rawName), email, users.encodePassword(password), studentNumber,
                facultyId, groupId, code, now.plus(codeValidity));
        notifier.sendRegistrationCode(email, code, codeValidity);
        return new User(0, normalizeName(rawName), email, "", Role.student, studentNumber,
                faculty.getName(), group.getTerm(), null, true);
    }

    @Transactional
    public User verifyRegistration(String rawEmail, String rawCode) {
        String email = validateStudentEmail(rawEmail);
        String code = requireValidCode(rawCode);
        PendingRegistration pending = jdbc.query("""
                SELECT full_name, email, password_hash, student_number, faculty_id,
                       student_group_id, verification_code, expires_at
                  FROM pending_registration
                 WHERE email = ?
                """, (rs, row) -> new PendingRegistration(rs.getString("full_name"),
                rs.getString("email"), rs.getString("password_hash"), rs.getString("student_number"),
                rs.getLong("faculty_id"), rs.getLong("student_group_id"),
                rs.getString("verification_code"), rs.getObject("expires_at", LocalDateTime.class)), email)
                .stream().findFirst()
                .orElseThrow(() -> invalidCode());
        if (!codesMatch(code, pending.verificationCode())
                || !pending.expiresAt().isAfter(LocalDateTime.now())) {
            throw invalidCode();
        }
        int claimed = jdbc.update("""
                DELETE FROM pending_registration
                 WHERE email = ? AND verification_code = ? AND expires_at > ?
                """, email, code, LocalDateTime.now());
        if (claimed != 1) {
            throw invalidCode();
        }
        long userId = users.insertUser(pending.name(), pending.email(), pending.passwordHash(), Role.student);
        users.createStudentProfile(userId, pending.studentNumber(), pending.facultyId(), pending.groupId());
        return users.requireUser(userId);
    }

    @Transactional
    public void startPasswordRecovery(String rawEmail) {
        String email = validateInstitutionalEmail(rawEmail);
        users.findUserByEmail(email).filter(User::isActive).ifPresent(user -> {
            LocalDateTime now = LocalDateTime.now();
            jdbc.update("""
                    UPDATE password_recovery_request
                       SET used_at = ?
                     WHERE user_id = ? AND used_at IS NULL
                    """, now, user.getId());
            String code = generateCode();
            jdbc.update("""
                    INSERT INTO password_recovery_request (user_id, verification_code, expires_at)
                    VALUES (?, ?, ?)
                    """, user.getId(), code, now.plus(codeValidity));
            try {
                notifier.sendPasswordRecoveryCode(email, code, codeValidity);
            } catch (RuntimeException ex) {
                LOGGER.error("Password recovery delivery failed for a submitted address", ex);
            }
        });
    }

    @Transactional
    public User resetPassword(String rawEmail, String rawCode, String newPassword, String confirmPassword) {
        String email = validateInstitutionalEmail(rawEmail);
        String code = requireValidCode(rawCode);
        validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        RecoveryRequest request = jdbc.query("""
                SELECT pr.id, pr.user_id, pr.verification_code, pr.expires_at
                  FROM password_recovery_request pr
                  JOIN app_user u ON u.id = pr.user_id
                 WHERE LOWER(u.email) = LOWER(?) AND pr.used_at IS NULL
                 ORDER BY pr.created_at DESC, pr.id DESC
                 LIMIT 1
                """, (rs, row) -> new RecoveryRequest(rs.getLong("id"), rs.getLong("user_id"),
                rs.getString("verification_code"), rs.getObject("expires_at", LocalDateTime.class)), email)
                .stream().findFirst()
                .orElseThrow(() -> invalidCode());
        if (!codesMatch(code, request.verificationCode())
                || !request.expiresAt().isAfter(LocalDateTime.now())) {
            throw invalidCode();
        }
        LocalDateTime now = LocalDateTime.now();
        int claimed = jdbc.update("""
                UPDATE password_recovery_request
                   SET used_at = ?
                 WHERE id = ? AND used_at IS NULL AND expires_at > ? AND verification_code = ?
                """, now, request.id(), now, code);
        if (claimed != 1) {
            throw invalidCode();
        }
        users.updatePassword(request.userId(), newPassword);
        return users.requireUser(request.userId());
    }

    private String validateStudentEmail(String rawEmail) {
        String email = validateInstitutionalEmail(rawEmail);
        String localPart = email.substring(0, email.indexOf('@'));
        if (!localPart.matches("[0-9]+")) {
            throw ApiException.badRequest(
                    "Para alumnos, el correo debe usar una matrícula numérica antes de @upsin.edu.mx.");
        }
        return email;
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

    private record PendingRegistration(String name, String email, String passwordHash,
            String studentNumber, long facultyId, long groupId, String verificationCode,
            LocalDateTime expiresAt) {
    }

    private record RecoveryRequest(long id, long userId, String verificationCode,
            LocalDateTime expiresAt) {
    }
}
