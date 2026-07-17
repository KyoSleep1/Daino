package com.daino.app.user.db.account;

import com.daino.app.shared.domain.DomainConflictException;
import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.user.domain.account.Administrator;
import com.daino.app.user.domain.account.Student;
import com.daino.app.user.domain.account.Teacher;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.identity.StudentNumber;
import com.daino.app.user.domain.repository.UserRepository;
import java.sql.PreparedStatement;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcUserRepository implements UserRepository {

  private static final String SELECT = """
      SELECT u.id, u.full_name, u.email, u.password_hash, u.role, u.active,
             sp.student_number, f.name faculty_name, sg.term_number, tp.academic_area
        FROM app_user u
        LEFT JOIN student_profile sp ON sp.user_id = u.id
        LEFT JOIN faculty f ON f.id = sp.faculty_id
        LEFT JOIN student_group sg ON sg.id = sp.active_group_id
        LEFT JOIN teacher_profile tp ON tp.user_id = u.id
      """;

  private final JdbcTemplate jdbc;

  public JdbcUserRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<UserAccount> findById(long id) {
    return jdbc.query(SELECT + " WHERE u.id = ?", (rs, row) -> map(rs), id)
        .stream().findFirst();
  }

  @Override
  public Optional<UserAccount> findByEmail(InstitutionalEmail email) {
    return jdbc.query(SELECT + " WHERE LOWER(u.email) = LOWER(?)", (rs, row) -> map(rs),
        email.value()).stream().findFirst();
  }

  @Override
  public UserAccount createStudent(FullName name, InstitutionalEmail email, String passwordHash,
      StudentNumber studentNumber, long facultyId, long groupId) {
    try {
      KeyHolder key = new GeneratedKeyHolder();
      jdbc.update(connection -> {
        PreparedStatement statement = connection.prepareStatement("""
            INSERT INTO app_user (full_name, email, password_hash, role)
            VALUES (?, ?, ?, 'STUDENT')
            """, new String[]{"id"});
        statement.setString(1, name.value());
        statement.setString(2, email.value());
        statement.setString(3, passwordHash);
        return statement;
      }, key);
      Number id = key.getKey();
      if (id == null) {
        throw new IllegalStateException("The database did not return the user identifier.");
      }
      jdbc.update("""
          INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id)
          VALUES (?, ?, ?, ?)
          """, id.longValue(), studentNumber.value(), facultyId, groupId);
      return findById(id.longValue()).orElseThrow(() ->
          new DomainNotFoundException("El usuario recién creado no pudo recuperarse."));
    } catch (DataIntegrityViolationException exception) {
      throw new DomainConflictException("Ya existe una cuenta con ese correo o matrícula.");
    }
  }

  @Override
  public void updatePasswordHash(long userId, String passwordHash) {
    if (jdbc.update("""
        UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
        """, passwordHash, userId) != 1) {
      throw new DomainNotFoundException("El usuario no existe.");
    }
  }

  @Override
  public UserAccount updateName(long userId, FullName name) {
    if (jdbc.update("""
        UPDATE app_user SET full_name = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
        """, name.value(), userId) != 1) {
      throw new DomainNotFoundException("El usuario no existe.");
    }
    return findById(userId)
        .orElseThrow(() -> new DomainNotFoundException("El usuario no existe."));
  }

  private UserAccount map(java.sql.ResultSet rs) throws java.sql.SQLException {
    long id = rs.getLong("id");
    FullName name = FullName.of(rs.getString("full_name"));
    InstitutionalEmail email = InstitutionalEmail.of(rs.getString("email"));
    String passwordHash = rs.getString("password_hash");
    boolean active = rs.getBoolean("active");
    return switch (UserRole.fromPersistence(rs.getString("role"))) {
      case STUDENT -> new Student(id, name, email, passwordHash,
          StudentNumber.of(rs.getString("student_number")), rs.getString("faculty_name"),
          (Integer) rs.getObject("term_number"), active);
      case TEACHER -> new Teacher(id, name, email, passwordHash,
          rs.getString("academic_area"), "", "", active);
      case ADMIN -> new Administrator(id, name, email, passwordHash, active);
    };
  }
}
