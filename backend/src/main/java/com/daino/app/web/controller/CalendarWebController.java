package com.daino.app.web.controller;

import java.time.LocalDate;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daino.app.application.calendar.CalendarApplicationService;
import com.daino.app.domain.DomainValidationException;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.web.CurrentWebUser;
import com.daino.app.web.form.NoteForm;

@Controller
public class CalendarWebController {
    private final CalendarApplicationService calendar;
    private final CurrentWebUser current;

    public CalendarWebController(CalendarApplicationService calendar, CurrentWebUser current) {
        this.calendar = calendar;
        this.current = current;
    }

    @GetMapping("/calendar")
    String month(@RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long editNote,
            Authentication authentication, Model model) {
        UserAccount user = current.require(authentication);
        NoteForm form = editNote == null ? new NoteForm() : NoteForm.from(calendar.note(editNote, user));
        addMonthModel(model, year, month, editNote, form, user);
        return "calendar/index";
    }

    @GetMapping("/calendar/day/{date}")
    String day(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication, Model model) {
        model.addAttribute("pageTitle", "Detalle del día");
        model.addAttribute("day", calendar.day(date, current.require(authentication)));
        return "calendar/day";
    }

    @PostMapping("/notes")
    String create(@Valid @ModelAttribute("noteForm") NoteForm form, BindingResult errors,
            Authentication authentication, Model model, RedirectAttributes redirect) {
        UserAccount user = current.require(authentication);
        if (!errors.hasErrors()) {
            try {
                calendar.createNote(form.getTitle(), form.getDate(), form.getTime(), form.getInfo(), user);
                redirect.addFlashAttribute("successMessage", "Nota creada correctamente.");
                return redirectToMonth(form.getDate());
            } catch (DomainValidationException exception) {
                errors.reject("note", exception.getMessage());
            }
        }
        LocalDate selected = form.getDate() == null ? LocalDate.now() : form.getDate();
        addMonthModel(model, selected.getYear(), selected.getMonthValue(), null, form, user);
        return "calendar/index";
    }

    @PostMapping("/notes/{id}")
    String update(@PathVariable long id, @Valid @ModelAttribute("noteForm") NoteForm form,
            BindingResult errors, Authentication authentication, Model model,
            RedirectAttributes redirect) {
        UserAccount user = current.require(authentication);
        if (!errors.hasErrors()) {
            try {
                calendar.updateNote(id, form.getTitle(), form.getDate(), form.getTime(),
                        form.getInfo(), user);
                redirect.addFlashAttribute("successMessage", "Nota actualizada correctamente.");
                return redirectToMonth(form.getDate());
            } catch (DomainValidationException exception) {
                errors.reject("note", exception.getMessage());
            }
        }
        LocalDate selected = form.getDate() == null ? LocalDate.now() : form.getDate();
        addMonthModel(model, selected.getYear(), selected.getMonthValue(), id, form, user);
        return "calendar/index";
    }

    @PostMapping("/notes/{id}/delete")
    String delete(@PathVariable long id, Authentication authentication,
            RedirectAttributes redirect) {
        calendar.deleteNote(id, current.require(authentication));
        redirect.addFlashAttribute("successMessage", "Nota eliminada correctamente.");
        return "redirect:/calendar";
    }

    private void addMonthModel(Model model, Integer year, Integer month, Long editingNoteId,
            NoteForm form, UserAccount user) {
        model.addAttribute("pageTitle", "Calendario");
        model.addAttribute("calendar", calendar.month(year, month, user));
        if (!model.containsAttribute("noteForm")) model.addAttribute("noteForm", form);
        model.addAttribute("editingNoteId", editingNoteId);
    }

    private String redirectToMonth(LocalDate date) {
        return "redirect:/calendar?year=" + date.getYear() + "&month=" + date.getMonthValue();
    }
}
