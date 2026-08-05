package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.daino.app.schedule.domain.aggregate.ScheduleStatus;
import com.daino.app.schedule.service.management.ScheduleApplicationService;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.repository.UserRepository;
import java.io.ByteArrayOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ScheduleSourceOfTruthTests {

  @Autowired
  ScheduleApplicationService schedules;
  @Autowired
  UserRepository users;
  @Autowired
  JdbcTemplate jdbc;

  @Test
  void officialPdfNeverCreatesLoginAccountsAndCanPublishWithoutManualMapping() throws Exception {
    var administrator = users.findByEmail(InstitutionalEmail.of("admin@upsin.edu.mx"))
        .orElseThrow();

    long scheduleId = schedules.upload(null, officialPdf(), "fuente-oficial.pdf", administrator)
        .scheduleIds().getFirst();
    var schedule = schedules.review(scheduleId, administrator);

    assertThat(schedule.slots()).hasSize(5).allSatisfy(slot -> {
      assertThat(slot.subjectCode()).isEqualTo("SRC-1");
      assertThat(slot.subjectName()).isEqualTo("MATERIA FUENTE OFICIAL");
      assertThat(slot.teacher()).isEqualTo("Dra. Nueva Docente Prueba");
      assertThat(slot.courseOfferingId()).isNull();
    });
    assertThat(schedule.hasPendingReview()).isFalse();
    assertThat(jdbc.queryForObject("SELECT name FROM subject WHERE code='SRC-1'", String.class))
        .isEqualTo("Materia Fuente Oficial");
    assertThat(jdbc.queryForObject("""
        SELECT COUNT(*) FROM app_user
         WHERE full_name='Nueva Docente Prueba' OR email LIKE 'horario.%@upsin.edu.mx'
        """, Long.class)).isZero();

    schedules.publish(scheduleId, administrator);

    assertThat(schedules.review(scheduleId, administrator).status())
        .isEqualTo(ScheduleStatus.PUBLISHED);
  }

  private byte[] officialPdf() throws Exception {
    try (PDDocument document = new PDDocument();
         ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
      PDPage page = new PDPage(PDRectangle.A4);
      document.addPage(page);
      PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
      try (PDPageContentStream content = new PDPageContentStream(document, page)) {
        text(content, font, 40, 810, "HORARIO DE GRUPO DPE-RG-14");
        text(content, font, 40, 790,
            "Programa Educativo: TIID PERIODO: MAYO AGOSTO 2026 GRUPO/GRADO TIID3-1");
        text(content, font, 20, 590, "07:00 - 07:50");
        text(content, font, 115, 590, "SRC-1 LAB-1");
        text(content, font, 210, 590, "SRC-1 LAB-1");
        text(content, font, 300, 590, "SRC-1 LAB-1");
        text(content, font, 395, 590, "SRC-1 LAB-1");
        text(content, font, 490, 590, "SRC-1 LAB-1");
        text(content, font, 27, 140, "SRC-1");
        text(content, font, 125, 140, "MATERIA FUENTE OFICIAL");
        text(content, font, 315, 140, "Dra. Nueva Docente Prueba");
        text(content, font, 545, 140, "1");
      }
      document.save(bytes);
      return bytes.toByteArray();
    }
  }

  private void text(PDPageContentStream content, PDType1Font font, float x, float y,
      String value) throws Exception {
    content.beginText();
    content.setFont(font, 8);
    content.newLineAtOffset(x, y);
    content.showText(value);
    content.endText();
  }
}
