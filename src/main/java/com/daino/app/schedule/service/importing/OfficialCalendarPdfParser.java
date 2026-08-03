package com.daino.app.schedule.service.importing;

import com.daino.app.shared.domain.DomainValidationException;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.springframework.stereotype.Component;

@Component
public final class OfficialCalendarPdfParser {

  private static final List<String> DAYS = List.of("Lunes", "Martes", "Miércoles", "Jueves",
      "Viernes");
  private static final Pattern GROUP_PATTERN = Pattern.compile("\\b([A-Z]{1,8}\\d{1,2}-[1-5])\\b",
      Pattern.CASE_INSENSITIVE);
  private static final Pattern PERIOD_PATTERN = Pattern.compile(
      "PERIODO:\\s*(.+?)(?:GRUPO/GRADO|Nombre del Tutor|HORARIO)",
      Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
  private static final Pattern PROGRAM_PATTERN = Pattern.compile(
      "Programa Educativo:\\s*(.+?)\\s*PERIODO", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
  private static final Pattern TUTOR_PATTERN = Pattern.compile(
      "Nombre del Tutor:\\s*(.+?)\\s*GRUPO/GRADO", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
  private static final Pattern OFFICIAL_MARKER = Pattern.compile("HORARIO\\s+DE\\s+GRUPO|DPE-RG-14",
      Pattern.CASE_INSENSITIVE);
  private static final Pattern TIME_PATTERN = Pattern.compile(
      "(\\d{1,2}:\\d{2})\\s*-\\s*(\\d{1,2}:\\d{2})");
  private static final Pattern LEGEND_CODE_PATTERN = Pattern.compile(
      "^([A-Z][A-Z0-9]*(?:-[A-Z0-9]+)+|TUTOR[IÍ]A)\\s+(.+)$");
  private static final Pattern TITLED_TEACHER_PATTERN = Pattern.compile(
      "(Ing\\.|MC\\.|M\\.C\\.|Lcda\\.|Lcdo\\.|Lic\\.|Dr\\.|Dra\\.|Mtro\\.|Mtra\\.)\\s+");
  private static final Pattern UNTITLED_TEACHER_PATTERN = Pattern.compile(
      "\\s+(Gustavo\\b|[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+\\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+)\\s+");

  public List<ParsedCalendar> parseAll(byte[] bytes) {
    try (PDDocument document = Loader.loadPDF(bytes)) {
      if (document.isEncrypted()) {
        throw new DomainValidationException("El PDF no debe estar encriptado.");
      }
      if (document.getNumberOfPages() == 0) {
        throw new DomainValidationException("El PDF no contiene páginas.");
      }

      List<ParsedCalendar> calendars = new ArrayList<>();
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      PDFTextStripper legendStripper = new PDFTextStripper();
      legendStripper.setSortByPosition(false);
      for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
        stripper.setStartPage(pageIndex + 1);
        stripper.setEndPage(pageIndex + 1);
        String text = stripper.getText(document);
        if (!OFFICIAL_MARKER.matcher(text).find()) {
          continue;
        }
        String officialGroup = detectGroup(text);
        PageCandidate candidate = new PageCandidate(pageIndex, text, officialGroup);
        legendStripper.setStartPage(pageIndex + 1);
        legendStripper.setEndPage(pageIndex + 1);
        Map<String, LegendEntry> legend = parseLegend(legendStripper.getText(document));
        List<String> warnings = new ArrayList<>();
          if (officialGroup.isBlank()) {
              warnings.add("No se pudo detectar el grupo de esta pagina.");
          }
          if (legend.isEmpty()) {
              warnings.add(
                  "No se pudo leer la leyenda de materias; se guardaron claves y salones cuando fue posible.");
          }
        List<ParsedScheduleSlot> slots = extractSlots(document.getPage(pageIndex), legend,
            warnings);
        if (slots.isEmpty()) {
          warnings.add("No se pudieron leer clases dentro de la cuadricula del horario.");
        }
        calendars.add(new ParsedCalendar(pageIndex + 1, document.getNumberOfPages(),
            clean(matchGroup(PROGRAM_PATTERN, text)), clean(matchGroup(PERIOD_PATTERN, text)),
            officialGroup, clean(matchGroup(TUTOR_PATTERN, text)), slots, warnings));
      }
        if (calendars.isEmpty()) {
            throw new DomainValidationException(
                "El PDF no contiene paginas con la estructura oficial de horarios.");
        }
      return calendars;
    } catch (IOException exception) {
      throw new DomainValidationException("No se pudo leer el PDF del horario.");
    }
  }

  public ParsedCalendar parse(byte[] bytes, String selectedGroupLabel) {
    return parseAll(bytes).stream()
        .filter(calendar -> matchesSelectedGroup(calendar.officialGroup(), selectedGroupLabel))
        .findFirst().orElseThrow(() -> new DomainValidationException(
            "No se encontro una pagina para el grupo seleccionado dentro del PDF."));
  }

  private List<ParsedScheduleSlot> extractSlots(PDPage page, Map<String, LegendEntry> legend,
      List<String> warnings) throws IOException {
    float width = page.getCropBox().getWidth();
    float height = page.getCropBox().getHeight();
    double left = width * 0.0235;
    double right = width * 0.975;
    double timeWidth = width * 0.144;
    double bodyTop = height * 0.281;
    double bodyBottom = height * 0.756;
    double rowHeight = (bodyBottom - bodyTop) / 14.0;
    double dayWidth = (right - left - timeWidth) / DAYS.size();

    PDFTextStripperByArea area = new PDFTextStripperByArea();
    area.setSortByPosition(true);
    for (int row = 0; row < 14; row++) {
      double y = bodyTop + row * rowHeight;
      area.addRegion(timeRegion(row), new Rectangle2D.Double(left, y, timeWidth, rowHeight));
      for (int day = 0; day < DAYS.size(); day++) {
        double x = left + timeWidth + day * dayWidth;
        area.addRegion(cellRegion(row, day), new Rectangle2D.Double(x, y, dayWidth, rowHeight));
      }
    }
    area.extractRegions(page);

    List<ParsedScheduleSlot> slots = new ArrayList<>();
    for (int row = 0; row < 14; row++) {
      LocalTime[] times = parseTimes(area.getTextForRegion(timeRegion(row)));
      if (times == null) {
        continue;
      }
      for (int day = 0; day < DAYS.size(); day++) {
        CellParts cell = parseCell(area.getTextForRegion(cellRegion(row, day)), legend);
        if (cell == null) {
          continue;
        }
        slots.add(new ParsedScheduleSlot(day(day), times[0], times[1], cell.subjectCode(),
            cell.subjectName(), cell.teacher(), cell.room()));
      }
    }
    if (slots.size() < 5) {
      warnings.add(
          "La extracción encontró pocas clases; revisar visualmente contra el PDF oficial.");
    }
    return slots;
  }

  private CellParts parseCell(String raw, Map<String, LegendEntry> legend) {
    String compact = clean(raw);
    if (compact.isBlank() || ScheduleTextNormalizer.withoutAccents(compact).contains("receso")) {
      return null;
    }
    String normalized = normalizeForCode(compact);
    List<LegendEntry> byLongestCode = legend.values().stream()
        .sorted(Comparator.comparingInt((LegendEntry entry) -> entry.normalizedCode().length())
            .reversed())
        .toList();
    for (LegendEntry entry : byLongestCode) {
      if (normalized.startsWith(entry.normalizedCode())) {
        String room = compact.substring(Math.min(compact.length(), entry.code().length())).trim();
        return new CellParts(entry.code(), entry.subjectName(), entry.teacher(), room);
      }
    }
    String[] parts = compact.split("\\s+", 2);
    if (!LEGEND_CODE_PATTERN.matcher(compact + " placeholder").matches()) {
      return null;
    }
    return new CellParts(parts[0], "", "", parts.length > 1 ? parts[1] : "");
  }

  private Map<String, LegendEntry> parseLegend(String text) {
    Map<String, LegendEntry> legend = new LinkedHashMap<>();
    for (String rawLine : text.split("\\R")) {
      String line = clean(rawLine);
      Matcher matcher = LEGEND_CODE_PATTERN.matcher(line);
      if (!matcher.find()) {
        continue;
      }
      String code = matcher.group(1);
      String remainder = matcher.group(2).replaceAll("\\s+\\d+$", "").trim();
      String subjectName = remainder;
      String teacher = "";
      int start = teacherStart(remainder);
      if (start >= 0) {
        subjectName = remainder.substring(0, start).trim();
        teacher = remainder.substring(start).trim();
      }
      subjectName = canonicalSubjectName(code, subjectName);
      legend.put(normalizeForCode(code),
          new LegendEntry(code, subjectName, teacher, normalizeForCode(code)));
    }
    return legend;
  }

  private String canonicalSubjectName(String code, String extracted) {
    return switch (normalizeForCode(code)) {
      case "tdptd1" -> "DESARROLLO DEL PENSAMIENTO Y TOMA DE DECISIONES";
      case "dntft" -> "DESARROLLO DE NEGOCIOS PARA TECNOLOGÍAS DE LA INFORMACIÓN";
      case "prmft" -> "PROGRAMACIÓN MÓVIL";
      default -> extracted;
    };
  }

  private int teacherStart(String remainder) {
    Matcher titled = TITLED_TEACHER_PATTERN.matcher(remainder);
    if (titled.find()) {
      return titled.start(1);
    }
    Matcher untitled = UNTITLED_TEACHER_PATTERN.matcher(" " + remainder + " ");
    return untitled.find() ? Math.max(0, untitled.start(1) - 1) : -1;
  }

  private LocalTime[] parseTimes(String raw) {
    Matcher matcher = TIME_PATTERN.matcher(clean(raw));
    if (!matcher.find()) {
      return null;
    }
    return new LocalTime[]{parseTime(matcher.group(1)), parseTime(matcher.group(2))};
  }

  private LocalTime parseTime(String value) {
    String[] parts = value.split(":");
    return LocalTime.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
  }

  private DayOfWeek day(int index) {
    return DayOfWeek.of(index + 1);
  }

  private String detectGroup(String text) {
    Matcher matcher = GROUP_PATTERN.matcher(clean(text));
    return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : "";
  }

  private boolean matchesSelectedGroup(String officialGroup, String selectedGroupLabel) {
    String official = normalizeGroup(officialGroup);
    String selected = normalizeGroup(selectedGroupLabel);
    return !official.isBlank() && !selected.isBlank()
        && (official.equals(selected) || official.endsWith(selected) || selected.endsWith(
        official));
  }

  private String normalizeGroup(String value) {
    return ScheduleTextNormalizer.withoutAccents(value).replaceAll("[^a-z0-9-]", "");
  }

  private String matchGroup(Pattern pattern, String text) {
    Matcher matcher = pattern.matcher(text);
    return matcher.find() ? matcher.group(1) : "";
  }

  private String clean(String value) {
    return value == null ? "" : value.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
  }

  private String normalizeForCode(String value) {
    return ScheduleTextNormalizer.alphanumeric(value);
  }

  private String timeRegion(int row) {
    return "time-" + row;
  }

  private String cellRegion(int row, int day) {
    return "cell-" + row + "-" + day;
  }

  public record ParsedCalendar(
      int sourcePage,
      int sourcePageCount,
      String program,
      String period,
      String officialGroup,
      String tutor,
      List<ParsedScheduleSlot> slots,
      List<String> warnings) {

  }

  public record ParsedScheduleSlot(
      DayOfWeek day,
      LocalTime startTime,
      LocalTime endTime,
      String subjectCode,
      String subjectName,
      String teacher,
      String room) {

    public ParsedScheduleSlot {
      subjectCode = cleanValue(subjectCode);
      subjectName = cleanValue(subjectName);
      teacher = cleanValue(teacher);
      room = cleanValue(room);
      if (subjectName.isBlank()) {
        subjectName = subjectCode;
      }
      if (day == null || startTime == null || endTime == null || !endTime.isAfter(startTime)) {
        throw new DomainValidationException("El bloque extraido del horario no es valido.");
      }
    }

    private static String cleanValue(String value) {
      return value == null ? "" : value.strip();
    }
  }

  private record PageCandidate(int pageIndex, String text, String officialGroup) {

  }

  private record LegendEntry(String code, String subjectName, String teacher,
                             String normalizedCode) {

  }

  private record CellParts(String subjectCode, String subjectName, String teacher, String room) {

  }
}
