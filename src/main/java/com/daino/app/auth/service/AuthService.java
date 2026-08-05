package com.daino.app.auth.service;

import com.daino.app.academic.domain.repository.AcademicCatalogRepository;
import com.daino.app.academic.domain.catalog.StudentGroup;
import com.daino.app.auth.domain.AuthenticationRepository;
import com.daino.app.auth.domain.AuthenticationRepository.PendingRegistration;
import com.daino.app.auth.domain.AuthenticationRepository.RecoveryRequest;
import com.daino.app.settings.domain.ApplicationSettingsRepository;
import com.daino.app.shared.domain.DomainAccessDeniedException;
import com.daino.app.shared.domain.DomainConflictException;
import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.identity.PasswordPolicy;
import com.daino.app.user.domain.identity.StudentNumber;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.repository.UserRepository;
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

@Service
public class AuthService {

  private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);

  private final AuthenticationRepository authentication;
  private final UserRepository users;
  private final PasswordEncoder passwords;
  private final AcademicCatalogRepository academicCatalog;
  private final ApplicationSettingsRepository settings;
  private final VerificationCodeNotifier notifier;
  private final Duration codeValidity;
  private final boolean mailEnabled;
  private final SecureRandom random = new SecureRandom();

  public AuthService(AuthenticationRepository authentication, UserRepository users,
      PasswordEncoder passwords, AcademicCatalogRepository academicCatalog,
      ApplicationSettingsRepository settings, VerificationCodeNotifier notifier,
      @Value("${daino.auth.code-validity:15m}") Duration codeValidity,
      @Value("${daino.auth.mail-enabled:false}") boolean mailEnabled) {
    this.authentication = authentication;
    this.users = users;
    this.passwords = passwords;
    this.academicCatalog = academicCatalog;
    this.settings = settings;
    this.notifier = notifier;
    this.codeValidity = codeValidity;
    this.mailEnabled = mailEnabled;
  }

  public boolean mailEnabled() {
    return mailEnabled;
  }

  public UserAccount login(String rawEmail, String password) {
    InstitutionalEmail email = InstitutionalEmail.of(rawEmail);
    UserAccount user = users.findByEmail(email)
        .orElseThrow(this::invalidCredentials);
    if (!user.active() || !passwords.matches(required(password, "Escribe tu contraseña."),
        user.passwordHash())) {
      throw invalidCredentials();
    }
    return user;
  }

  @Transactional
  public void startRegistration(String rawName, String rawEmail, String password,
      String confirmPassword, long facultyId, String rawGroup) {
    if (!settings.load().studentSelfRegistrationEnabled()) {
      throw new DomainAccessDeniedException(
          "El autoregistro de alumnos está desactivado temporalmente.");
    }
    FullName name = FullName.of(rawName);
    PasswordPolicy.validate(password);
    if (!password.equals(confirmPassword)) {
      throw new DomainValidationException("Las contraseñas no coinciden.");
    }
    InstitutionalEmail email = InstitutionalEmail.of(rawEmail);
    StudentNumber studentNumber = studentNumber(email);
    LocalDateTime now = LocalDateTime.now();
    authentication.deleteExpiredRegistration(email, now);
    if (users.findByEmail(email).isPresent() || authentication.hasPendingRegistration(email)) {
      throw new DomainConflictException(
          "Ya existe una cuenta o registro pendiente con ese correo.");
    }
    String groupLabel = required(rawGroup, "Selecciona tu grupo.");
    StudentGroup group = academicCatalog.findGroupsByFacultyId(facultyId).stream()
        .filter(StudentGroup::active)
        .filter(candidate -> candidate.group().equals(groupLabel))
        .findFirst()
        .orElseThrow(() -> new DomainValidationException(
            "El grupo no pertenece a la carrera seleccionada."));
    String code = generateCode();
    authentication.savePendingRegistration(new PendingRegistration(name, email,
        passwords.encode(password), studentNumber, facultyId, group.id(), code,
        now.plus(codeValidity)));
    notifier.sendRegistrationCode(email.value(), code, codeValidity);
  }

  @Transactional
  public void verifyRegistration(String rawEmail, String rawCode) {
    InstitutionalEmail email = InstitutionalEmail.of(rawEmail);
    studentNumber(email);
    String code = validCode(rawCode);
    PendingRegistration pending = authentication.findPendingRegistration(email)
        .orElseThrow(this::invalidCode);
    if ((mailEnabled && !codesMatch(code, pending.verificationCode()))
        || !pending.expiresAt().isAfter(LocalDateTime.now())) {
      throw invalidCode();
    }
    String codeToConsume = mailEnabled ? code : pending.verificationCode();
    if (!authentication.consumePendingRegistration(email, codeToConsume, LocalDateTime.now())) {
      throw invalidCode();
    }
    users.createStudent(pending.name(), pending.email(), pending.passwordHash(),
        pending.studentNumber(), pending.facultyId(), pending.groupId());
  }

  @Transactional
  public void startPasswordRecovery(String rawEmail) {
    InstitutionalEmail email = InstitutionalEmail.of(rawEmail);
    users.findByEmail(email).filter(UserAccount::active).ifPresent(user -> {
      LocalDateTime now = LocalDateTime.now();
      authentication.invalidateRecoveryRequests(user.id(), now);
      String code = generateCode();
      authentication.saveRecoveryRequest(user.id(), code, now.plus(codeValidity));
      try {
        notifier.sendPasswordRecoveryCode(email.value(), code, codeValidity);
      } catch (RuntimeException exception) {
        LOGGER.error("Password recovery delivery failed for a submitted address", exception);
      }
    });
  }

  @Transactional
  public void resetPassword(String rawEmail, String rawCode, String newPassword,
      String confirmPassword) {
    InstitutionalEmail email = InstitutionalEmail.of(rawEmail);
    String code = validCode(rawCode);
    PasswordPolicy.validate(newPassword);
    if (!newPassword.equals(confirmPassword)) {
      throw new DomainValidationException("Las contraseñas no coinciden.");
    }
    RecoveryRequest request = authentication.findActiveRecovery(email)
        .orElseThrow(this::invalidCode);
    if ((mailEnabled && !codesMatch(code, request.verificationCode()))
        || !request.expiresAt().isAfter(LocalDateTime.now())) {
      throw invalidCode();
    }
    LocalDateTime now = LocalDateTime.now();
    String codeToConsume = mailEnabled ? code : request.verificationCode();
    if (!authentication.consumeRecovery(request.id(), codeToConsume, now)) {
      throw invalidCode();
    }
    users.updatePasswordHash(request.userId(), passwords.encode(newPassword));
  }

  private StudentNumber studentNumber(InstitutionalEmail email) {
    try {
      return StudentNumber.from(email);
    } catch (DomainValidationException exception) {
      throw new DomainValidationException(
          "Para alumnos, el correo debe usar una matrícula numérica antes de @upsin.edu.mx.");
    }
  }

  private String validCode(String rawCode) {
    String code = required(rawCode, "Escribe el código de verificación.");
    if (mailEnabled && !code.matches("^\\d{5}$")) {
      throw new DomainValidationException("El código de verificación debe tener 5 dígitos.");
    }
    return code;
  }

  private String required(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new DomainValidationException(message);
    }
    return value.strip();
  }

  private String generateCode() {
    return "%05d".formatted(random.nextInt(100_000));
  }

  private boolean codesMatch(String submitted, String stored) {
    return MessageDigest.isEqual(submitted.getBytes(StandardCharsets.UTF_8),
        stored.getBytes(StandardCharsets.UTF_8));
  }

  private DomainValidationException invalidCredentials() {
    return new DomainValidationException("Correo o contraseña incorrectos.");
  }

  private DomainValidationException invalidCode() {
    return new DomainValidationException("El código no es válido o ya expiró.");
  }
}
