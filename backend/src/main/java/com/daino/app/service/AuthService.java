package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.normalizeName;
import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.ValidationUtils.validateFullName;
import static com.daino.app.service.ValidationUtils.validateInstitutionalEmail;
import static com.daino.app.service.ValidationUtils.validateStrongPassword;
import static com.daino.app.service.ValidationUtils.validateVerificationCode;

import java.time.LocalDateTime;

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
    private final JdbcTemplate jdbc;
    private final UserService users;
    private final AcademicService academic;
    private final SettingsService settings;

    public AuthService(JdbcTemplate jdbc, UserService users, AcademicService academic,
            SettingsService settings) {
        this.jdbc = jdbc;
        this.users = users;
        this.academic = academic;
        this.settings = settings;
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
            throw ApiException.forbidden("El autoregistro de alumnos esta desactivado temporalmente.");
        }
        validateFullName(rawName);
        validateStrongPassword(password);
        if (!password.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        String email = validateStudentEmail(rawEmail);
        Long pending = jdbc.queryForObject("SELECT COUNT(*) FROM pending_registration WHERE email = ?",
                Long.class, email);
        if (users.findUserByEmail(email).isPresent() || pending != null && pending > 0) {
            throw ApiException.conflict("Ya existe una cuenta o registro pendiente con ese correo.");
        }
        String studentNumber = email.substring(0, email.indexOf('@'));
        StudentGroup group = academic.requireStudentGroup(groupId);
        if (group.getFacultyId() != facultyId) {
            throw ApiException.badRequest("El grupo no pertenece a la faculty seleccionada.");
        }
        Faculty faculty = academic.requireFaculty(facultyId);
        jdbc.update("""
                INSERT INTO pending_registration
                    (full_name, email, password_hash, student_number, faculty_id, student_group_id,
                     verification_code, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, normalizeName(rawName), email, users.encodePassword(password), studentNumber,
                facultyId, groupId, "12345", LocalDateTime.now().plusHours(24));
        return new User(0, normalizeName(rawName), email, "", Role.student, studentNumber,
                faculty.getName(), group.getTerm(), null, true);
    }

    @Transactional
    public User verifyRegistration(String rawEmail, String code) {
        String email = validateStudentEmail(rawEmail);
        validateVerificationCode(code);
        PendingRegistration pending = jdbc.query("""
                SELECT * FROM pending_registration WHERE email = ?
                """, (rs, row) -> new PendingRegistration(rs.getString("full_name"),
                rs.getString("email"), rs.getString("password_hash"), rs.getString("student_number"),
                rs.getLong("faculty_id"), rs.getLong("student_group_id"),
                rs.getObject("expires_at", LocalDateTime.class)), email).stream().findFirst()
                .orElseThrow(() -> ApiException.badRequest(
                        "No existe un registro pendiente para ese correo."));
        if (pending.expiresAt().isBefore(LocalDateTime.now())) {
            throw ApiException.badRequest("El registro pendiente ya expiro.");
        }
        long userId = users.insertUser(pending.name(), pending.email(), pending.passwordHash(), Role.student);
        users.createStudentProfile(userId, pending.studentNumber(), pending.facultyId(), pending.groupId());
        jdbc.update("DELETE FROM pending_registration WHERE email = ?", email);
        return users.requireUser(userId);
    }

    @Transactional
    public User resetPassword(String rawEmail, String code, String newPassword, String confirmPassword) {
        String email = validateInstitutionalEmail(rawEmail);
        validateVerificationCode(code);
        validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        User user = users.findUserByEmail(email)
                .orElseThrow(() -> ApiException.badRequest("No existe esa cuenta."));
        if (!"12345".equals(code)) {
            throw ApiException.badRequest("El código ya no es válido.");
        }
        users.updatePassword(user.getId(), newPassword);
        return users.requireUser(user.getId());
    }

    private String validateStudentEmail(String rawEmail) {
        String email = validateInstitutionalEmail(rawEmail);
        String localPart = email.substring(0, email.indexOf('@'));
        if (!localPart.matches("[0-9]+")) {
            throw ApiException.badRequest(
                    "Para alumnos, el correo debe usar una matricula numerica antes de @upsin.edu.mx.");
        }
        return email;
    }

    private record PendingRegistration(String name, String email, String passwordHash,
            String studentNumber, long facultyId, long groupId, LocalDateTime expiresAt) {
    }
}
