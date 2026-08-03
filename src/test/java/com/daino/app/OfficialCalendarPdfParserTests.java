package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.daino.app.schedule.service.importing.OfficialCalendarPdfParser;
import java.io.ByteArrayOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

class OfficialCalendarPdfParserTests {

  @Test
  void parserDetectsOfficialPageMetadataAndReturnsReviewWarnings() throws Exception {
    byte[] pdf;
    try (PDDocument document = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
      PDPage page = new PDPage();
      document.addPage(page);
      try (PDPageContentStream content = new PDPageContentStream(document, page)) {
        content.beginText();
        content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
        content.newLineAtOffset(40, 740);
        content.showText("HORARIO DE GRUPO DPE-RG-14");
        content.newLineAtOffset(0, -16);
        content.showText("Programa Educativo: TIID PERIODO: MAYO AGOSTO 2026 GRUPO/GRADO TIID3-1");
        content.endText();
      }
      document.save(bytes);
      pdf = bytes.toByteArray();
    }

    var parsed = new OfficialCalendarPdfParser().parseAll(pdf);

    assertThat(parsed).hasSize(1);
    assertThat(parsed.getFirst().officialGroup()).isEqualTo("TIID3-1");
    assertThat(parsed.getFirst().warnings()).isNotEmpty();
  }

  @Test
  void parserKeepsOverlappingLegendColumnsInPdfContentOrder() throws Exception {
    byte[] pdf;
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
        text(content, font, 115, 590, "E-TCDS1 CC1");

        text(content, font, 27, 140, "E-TCDS1");
        text(content, font, 125, 140,
            "TOPICOS DE CALIDAD PARA EL DISENO DE SOFTWARE");
        text(content, font, 315, 140, "MC. Gloria Irene Tellez Rodriguez");
        text(content, font, 545, 140, "6");
      }
      document.save(bytes);
      pdf = bytes.toByteArray();
    }

    var parsed = new OfficialCalendarPdfParser().parseAll(pdf);

    assertThat(parsed).hasSize(1);
    assertThat(parsed.getFirst().slots()).singleElement().satisfies(slot -> {
      assertThat(slot.subjectCode()).isEqualTo("E-TCDS1");
      assertThat(slot.subjectName()).isEqualTo("TOPICOS DE CALIDAD PARA EL DISENO DE SOFTWARE");
      assertThat(slot.teacher()).isEqualTo("MC. Gloria Irene Tellez Rodriguez");
      assertThat(slot.room()).isEqualTo("CC1");
    });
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
