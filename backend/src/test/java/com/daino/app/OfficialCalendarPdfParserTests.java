package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import com.daino.app.service.OfficialCalendarPdfParser;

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
}
