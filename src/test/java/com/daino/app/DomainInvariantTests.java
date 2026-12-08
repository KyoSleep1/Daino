package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.academic.domain.catalog.GroupGenerationPolicy;
import com.daino.app.academic.domain.subject.Subject;
import com.daino.app.academic.domain.subject.SubjectCode;
import com.daino.app.notification.domain.AbstractNotification;
import com.daino.app.notification.domain.NewsNotification;
import com.daino.app.notification.domain.NormalNotification;
import com.daino.app.notification.domain.UrgentNotification;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.account.Student;
import com.daino.app.user.domain.identity.StudentNumber;
import com.daino.app.user.domain.account.Teacher;
import com.daino.app.user.domain.account.Administrator;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import org.junit.jupiter.api.Test;

class DomainInvariantTests {

  @Test
  void fullNameNormalizesWhitespaceAndCapitalization() {
    assertThat(FullName.of("  maría   del rosario lópez-pérez ").value())
        .isEqualTo("María Del Rosario López-Pérez");
  }

  @Test
  void fullNameRejectsIncompleteNamesWithoutDependingOnHttp() {
    assertThatThrownBy(() -> FullName.of("Solo Nombre"))
        .isInstanceOf(DomainValidationException.class)
        .hasMessageContaining("3 partes de tu nombre");
  }

  @Test
  void institutionalEmailNormalizesAndStudentNumberComesFromItsLocalPart() {
    InstitutionalEmail email = InstitutionalEmail.of("  2026123456@UPSIN.EDU.MX ");

    assertThat(email.value()).isEqualTo("2026123456@upsin.edu.mx");
    assertThat(StudentNumber.from(email).value()).isEqualTo("2026123456");
  }

  @Test
  void institutionalEmailAndStudentNumberProtectTheirFormats() {
    assertThatThrownBy(() -> InstitutionalEmail.of("person@example.com"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> StudentNumber.of("A-123"))
        .isInstanceOf(DomainValidationException.class);
  }

  @Test
  void subjectProtectsCreditsCodeAndStateTransitions() {
    Subject subject = Subject.create("Programación Web", SubjectCode.of(" ti-401 "), 8,
        "Aplicaciones web");

    assertThat(subject.code().value()).isEqualTo("TI-401");
    assertThat(subject.deactivate().active()).isFalse();
    assertThat(subject.deactivate().activate().active()).isTrue();
    assertThatThrownBy(() -> Subject.create("Inválida", SubjectCode.of("BAD CODE"), -1, ""))
        .isInstanceOf(DomainValidationException.class);
  }

  @Test
  void userActivationProducesAValidNewStateWithoutPublicSetters() {
    UserAccount account = new Administrator(1, FullName.of("Usuario de Prueba Uno"),
        InstitutionalEmail.of("usuario@upsin.edu.mx"), "hash", true);

    assertThat(account.deactivate().active()).isFalse();
    assertThat(account.deactivate().activate().active()).isTrue();
    assertThat(account.active()).isTrue();
  }

  @Test
  void userRolesShareIdentityButKeepOnlyTheirOwnProfileState() {
    UserAccount student = new Student(1, FullName.of("Alumno de Prueba Uno"),
        InstitutionalEmail.of("2026123456@upsin.edu.mx"), "hash",
        StudentNumber.of("2026123456"), "Tecnologías de la Información", 3, true);
    UserAccount teacher = new Teacher(2, FullName.of("Profesor de Prueba Uno"),
        InstitutionalEmail.of("profesor@upsin.edu.mx"), "hash", "Tecnología", "", "", true);

    assertThat(student.role()).isEqualTo(UserRole.STUDENT);
    assertThat(teacher.role()).isEqualTo(UserRole.TEACHER);
    assertThat(student).isInstanceOf(Student.class);
    assertThat(teacher).isInstanceOf(Teacher.class);
  }

  @Test
  void teacherProfileProtectsLengthsAndUpdatesIntentionally() {
    Teacher teacher = new Teacher(2, FullName.of("Profesor de Prueba Uno"),
        InstitutionalEmail.of("profesor@upsin.edu.mx"), "Tecnología", "Biografía", "Ext. 1", true);

    Teacher updated = teacher.updateProfile(FullName.of("Profesor de Prueba Dos"),
        "Software", "Perfil actualizado", "Ext. 2");

    assertThat(updated.academicArea()).isEqualTo("Software");
    assertThat(teacher.academicArea()).isEqualTo("Tecnología");
    assertThatThrownBy(() -> new Teacher(2, teacher.name(), teacher.email(), "", "", "", true))
        .isInstanceOf(DomainValidationException.class);
  }

  @Test
  void initialGroupPolicyCreatesEveryTermAndSectionExactlyOnce() {
    var groups = new GroupGenerationPolicy().initialGroups();
    assertThat(groups).hasSize(45);
    assertThat(groups).extracting(GroupGenerationPolicy.GroupCoordinates::label)
        .doesNotHaveDuplicates().contains("1-1", "9-5");
  }

  @Test
  void notificationFactoryUsesTheRequestedTypeContractWithConcreteSubtypes() {
    assertThat(AbstractNotification.create("academic", "Aviso", "Contenido"))
        .isInstanceOf(NewsNotification.class)
        .extracting(AbstractNotification::getType).isEqualTo("academic");
    assertThat(AbstractNotification.create("general", "Aviso", "Contenido"))
        .isInstanceOf(NormalNotification.class)
        .extracting(AbstractNotification::getType).isEqualTo("general");
    assertThat(AbstractNotification.create("urgent", "Aviso", "Contenido"))
        .isInstanceOf(UrgentNotification.class)
        .extracting(AbstractNotification::getType).isEqualTo("urgent");
  }

  @Test
  void notificationModelProtectsContentAndRejectsUnknownTypes() {
    AbstractNotification notification = new UrgentNotification("  Aviso urgente  ",
        "  Contenido importante  ");

    assertThat(notification.title()).isEqualTo("Aviso urgente");
    assertThat(notification.message()).isEqualTo("Contenido importante");
    assertThatThrownBy(() -> AbstractNotification.create("news", "Aviso", "Contenido"))
        .isInstanceOf(DomainValidationException.class)
        .hasMessageContaining("tipo de notificación");
  }
}
