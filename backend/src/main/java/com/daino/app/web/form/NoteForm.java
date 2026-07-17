package com.daino.app.web.form;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

import com.daino.app.application.calendar.CalendarRepository;

public class NoteForm {
    @NotBlank(message = "El título es obligatorio.")
    @Size(max = 150, message = "El título no puede exceder 150 caracteres.")
    private String title = "";

    @NotNull(message = "La fecha es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotNull(message = "La hora es obligatoria.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime time;

    @Size(max = 1000, message = "La descripción no puede exceder 1000 caracteres.")
    private String info = "";

    public static NoteForm from(CalendarRepository.NoteItem note) {
        NoteForm form = new NoteForm();
        form.title = note.title();
        form.date = note.date();
        form.time = note.time();
        form.info = note.info();
        return form;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }
    public String getInfo() { return info; }
    public void setInfo(String info) { this.info = info; }
}
