package com.daino.app.infrastructure.persistence.jdbc;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.daino.app.application.auth.AuthenticationRepository;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.StudentNumber;

@Repository
public class JdbcAuthenticationRepository implements AuthenticationRepository {
    private final JdbcTemplate jdbc;

    public JdbcAuthenticationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void deleteExpiredRegistration(InstitutionalEmail email, LocalDateTime now) {
        jdbc.update("DELETE FROM pending_registration WHERE email = ? AND expires_at <= ?",
                email.value(), now);
    }

    @Override
    public boolean hasPendingRegistration(InstitutionalEmail email) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM pending_registration WHERE email = ?", Long.class, email.value());
        return count != null && count > 0;
    }

    @Override
    public void savePendingRegistration(PendingRegistration registration) {
        jdbc.update("""
                INSERT INTO pending_registration
                    (full_name, email, password_hash, student_number, faculty_id, student_group_id,
                     verification_code, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, registration.name().value(), registration.email().value(),
                registration.passwordHash(), registration.studentNumber().value(),
                registration.facultyId(), registration.groupId(), registration.verificationCode(),
                registration.expiresAt());
    }

    @Override
    public Optional<PendingRegistration> findPendingRegistration(InstitutionalEmail email) {
        return jdbc.query("""
                SELECT full_name, email, password_hash, student_number, faculty_id,
                       student_group_id, verification_code, expires_at
                  FROM pending_registration
                 WHERE email = ?
                """, (rs, row) -> new PendingRegistration(FullName.of(rs.getString("full_name")),
                InstitutionalEmail.of(rs.getString("email")), rs.getString("password_hash"),
                StudentNumber.of(rs.getString("student_number")), rs.getLong("faculty_id"),
                rs.getLong("student_group_id"), rs.getString("verification_code"),
                rs.getObject("expires_at", LocalDateTime.class)), email.value())
                .stream().findFirst();
    }

    @Override
    public boolean consumePendingRegistration(InstitutionalEmail email, String code,
            LocalDateTime now) {
        return jdbc.update("""
                DELETE FROM pending_registration
                 WHERE email = ? AND verification_code = ? AND expires_at > ?
                """, email.value(), code, now) == 1;
    }

    @Override
    public void invalidateRecoveryRequests(long userId, LocalDateTime now) {
        jdbc.update("""
                UPDATE password_recovery_request
                   SET used_at = ?
                 WHERE user_id = ? AND used_at IS NULL
                """, now, userId);
    }

    @Override
    public void saveRecoveryRequest(long userId, String code, LocalDateTime expiresAt) {
        jdbc.update("""
                INSERT INTO password_recovery_request (user_id, verification_code, expires_at)
                VALUES (?, ?, ?)
                """, userId, code, expiresAt);
    }

    @Override
    public Optional<RecoveryRequest> findActiveRecovery(InstitutionalEmail email) {
        return jdbc.query("""
                SELECT pr.id, pr.user_id, pr.verification_code, pr.expires_at
                  FROM password_recovery_request pr
                  JOIN app_user u ON u.id = pr.user_id
                 WHERE LOWER(u.email) = LOWER(?) AND pr.used_at IS NULL
                 ORDER BY pr.created_at DESC, pr.id DESC
                 LIMIT 1
                """, (rs, row) -> new RecoveryRequest(rs.getLong("id"), rs.getLong("user_id"),
                rs.getString("verification_code"),
                rs.getObject("expires_at", LocalDateTime.class)), email.value())
                .stream().findFirst();
    }

    @Override
    public boolean consumeRecovery(long requestId, String code, LocalDateTime now) {
        return jdbc.update("""
                UPDATE password_recovery_request
                   SET used_at = ?
                 WHERE id = ? AND used_at IS NULL AND expires_at > ? AND verification_code = ?
                """, now, requestId, now, code) == 1;
    }
}
