package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.daino.app.domain.DomainValidationException;
import com.daino.app.domain.academic.Subject;
import com.daino.app.domain.academic.SubjectCode;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.StudentNumber;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRole;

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
                .hasMessageContaining("mínimo 3 palabras");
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
        UserAccount account = new UserAccount(1, FullName.of("Usuario de Prueba Uno"),
                InstitutionalEmail.of("usuario@upsin.edu.mx"), "hash", UserRole.ADMIN,
                null, null, null, null, true);

        assertThat(account.deactivate().active()).isFalse();
        assertThat(account.deactivate().activate().active()).isTrue();
        assertThat(account.active()).isTrue();
    }
}
