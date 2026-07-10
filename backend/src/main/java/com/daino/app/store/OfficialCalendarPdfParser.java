package com.daino.app.store;

import static com.daino.app.common.ValidationUtils.stripAccents;

import java.awt.geom.Rectangle2D;
import java.io.IOException;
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

import com.daino.app.common.ApiException;
import com.daino.app.domain.ScheduleSlot;

public final class OfficialCalendarPdfParser {

    private static final List<String> DAYS = List.of("Lunes", "Martes", "Miércoles", "Jueves", "Viernes");
    private static final Pattern GROUP_PATTERN = Pattern.compile("GRUPO/GRADO:\\s*([A-Z0-9-]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern PERIOD_PATTERN = Pattern.compile("PERIODO:\\s*(.+?)(?:GRUPO/GRADO|Nombre del Tutor|HORARIO)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern PROGRAM_PATTERN = Pattern.compile("Programa Educativo:\\s*(.+?)\\s*PERIODO", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern TUTOR_PATTERN = Pattern.compile("Nombre del Tutor:\\s*(.+?)\\s*GRUPO/GRADO", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern OFFICIAL_MARKER = Pattern.compile("HORARIO\\s+DE\\s+GRUPO|DPE-RG-14", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2}:\\d{2})\\s*-\\s*(\\d{1,2}:\\d{2})");
    private static final Pattern LEGEND_CODE_PATTERN = Pattern.compile("^([A-Z]-[A-Z0-9]+(?:-\\d+)?|TUTOR[IÍ]A)\\s+(.+)$");
    private static final Pattern TEACHER_START_PATTERN = Pattern.compile("\\s+(Ing\\.|MC\\.|M\\.C\\.|Lcda\\.|Lic\\.|Dr\\.|Dra\\.|Gustavo\\b|[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+\\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+)\\s+");

    public ParsedCalendar parse(byte[] bytes, String selectedGroupLabel) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) {
                throw ApiException.badRequest("El PDF no debe estar encriptado.");
            }
            if (document.getNumberOfPages() == 0) {
                throw ApiException.badRequest("El PDF no contiene páginas.");
            }

            List<PageCandidate> candidates = new ArrayList<>();
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
                stripper.setStartPage(pageIndex + 1);
                stripper.setEndPage(pageIndex + 1);
                String text = stripper.getText(document);
                if (!OFFICIAL_MARKER.matcher(text).find()) {
                    continue;
                }
                String officialGroup = detectGroup(text);
                if (matchesSelectedGroup(officialGroup, selectedGroupLabel)) {
                    candidates.add(new PageCandidate(pageIndex, text, officialGroup));
                }
            }

            if (candidates.isEmpty()) {
                throw ApiException.badRequest("No se encontró una página para el grupo seleccionado dentro del PDF.");
            }
            if (candidates.size() > 1) {
                throw ApiException.badRequest("El PDF contiene varias páginas que coinciden con el grupo seleccionado.");
            }

            PageCandidate candidate = candidates.getFirst();
            Map<String, LegendEntry> legend = parseLegend(candidate.text());
            List<String> warnings = new ArrayList<>();
            if (legend.isEmpty()) {
                warnings.add("No se pudo leer la leyenda de materias; se guardaron claves y salones cuando fue posible.");
            }
            List<ScheduleSlot> slots = extractSlots(document.getPage(candidate.pageIndex()), legend, warnings);
            if (slots.isEmpty()) {
                throw ApiException.badRequest("No se pudieron leer clases dentro de la cuadrícula del horario.");
            }

            return new ParsedCalendar(
                    candidate.pageIndex() + 1,
                    document.getNumberOfPages(),
                    clean(matchGroup(PROGRAM_PATTERN, candidate.text())),
                    clean(matchGroup(PERIOD_PATTERN, candidate.text())),
                    candidate.officialGroup(),
                    clean(matchGroup(TUTOR_PATTERN, candidate.text())),
                    slots,
                    warnings);
        } catch (IOException exception) {
            throw ApiException.badRequest("No se pudo leer el PDF del horario.");
        }
    }

    private List<ScheduleSlot> extractSlots(PDPage page, Map<String, LegendEntry> legend, List<String> warnings) throws IOException {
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

        List<ScheduleSlot> slots = new ArrayList<>();
        for (int row = 0; row < 14; row++) {
            String[] times = parseTimes(area.getTextForRegion(timeRegion(row)));
            if (times == null) {
                continue;
            }
            for (int day = 0; day < DAYS.size(); day++) {
                CellParts cell = parseCell(area.getTextForRegion(cellRegion(row, day)), legend);
                if (cell == null) {
                    continue;
                }
                slots.add(new ScheduleSlot(DAYS.get(day), times[0], times[1], cell.subjectCode(),
                        cell.subjectName(), cell.teacher(), cell.room()));
            }
        }
        if (slots.size() < 5) {
            warnings.add("La extracción encontró pocas clases; revisar visualmente contra el PDF oficial.");
        }
        return slots;
    }

    private CellParts parseCell(String raw, Map<String, LegendEntry> legend) {
        String compact = clean(raw);
        if (compact.isBlank() || stripAccents(compact).contains("receso")) {
            return null;
        }
        String normalized = normalizeForCode(compact);
        List<LegendEntry> byLongestCode = legend.values().stream()
                .sorted(Comparator.comparingInt((LegendEntry entry) -> entry.normalizedCode().length()).reversed())
                .toList();
        for (LegendEntry entry : byLongestCode) {
            if (normalized.startsWith(entry.normalizedCode())) {
                String room = compact.substring(Math.min(compact.length(), entry.code().length())).trim();
                return new CellParts(entry.code(), entry.subjectName(), entry.teacher(), room);
            }
        }
        String[] parts = compact.split("\\s+", 2);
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
            Matcher teacherMatcher = TEACHER_START_PATTERN.matcher(" " + remainder + " ");
            if (teacherMatcher.find()) {
                int start = Math.max(0, teacherMatcher.start(1) - 1);
                subjectName = remainder.substring(0, start).trim();
                teacher = remainder.substring(start).trim();
            }
            legend.put(normalizeForCode(code), new LegendEntry(code, subjectName, teacher, normalizeForCode(code)));
        }
        return legend;
    }

    private String[] parseTimes(String raw) {
        Matcher matcher = TIME_PATTERN.matcher(clean(raw));
        if (!matcher.find()) {
            return null;
        }
        return new String[] { normalizeTime(matcher.group(1)), normalizeTime(matcher.group(2)) };
    }

    private String normalizeTime(String value) {
        String[] parts = value.split(":");
        return String.format(Locale.ROOT, "%02d:%s", Integer.parseInt(parts[0]), parts[1]);
    }

    private String detectGroup(String text) {
        Matcher matcher = GROUP_PATTERN.matcher(clean(text));
        if (!matcher.find()) {
            return "";
        }
        String value = matcher.group(1);
        Matcher groupMatcher = Pattern.compile("([A-Z]+\\d+-\\d+|\\d+-\\d+)").matcher(value);
        return groupMatcher.find() ? groupMatcher.group(1) : value;
    }

    private boolean matchesSelectedGroup(String officialGroup, String selectedGroupLabel) {
        String official = normalizeGroup(officialGroup);
        String selected = normalizeGroup(selectedGroupLabel);
        return !official.isBlank() && !selected.isBlank()
                && (official.equals(selected) || official.endsWith(selected) || selected.endsWith(official));
    }

    private String normalizeGroup(String value) {
        return stripAccents(value).replaceAll("[^a-z0-9-]", "");
    }

    private String matchGroup(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : "";
    }

    private String clean(String value) {
        return value == null ? "" : value.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
    }

    private String normalizeForCode(String value) {
        return stripAccents(value).replaceAll("[^a-z0-9]", "");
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
            List<ScheduleSlot> slots,
            List<String> warnings) {
    }

    private record PageCandidate(int pageIndex, String text, String officialGroup) {
    }

    private record LegendEntry(String code, String subjectName, String teacher, String normalizedCode) {
    }

    private record CellParts(String subjectCode, String subjectName, String teacher, String room) {
    }
}
