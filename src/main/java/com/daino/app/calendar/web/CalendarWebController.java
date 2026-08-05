package com.daino.app.calendar.web;

import com.daino.app.calendar.service.CalendarApplicationService;
import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.shared.web.CurrentWebUser;
import com.daino.app.calendar.web.NoteForm;
import jakarta.validation.Valid;
import java.time.LocalDate;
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

@Controller
public class CalendarWebController {

  private final CalendarApplicationService calendar;
  private final CurrentWebUser current;

  public CalendarWebController(CalendarApplicationService calendar, CurrentWebUser current) {
    this.calendar = calendar;
    this.current = current;
  }

  @GetMapping("/calendar")
  String week(Authentication authentication, Model model) {
    model.addAttribute("pageTitle", "Horario");
    model.addAttribute("calendar", calendar.week(current.require(authentication)));
    return "calendar/index";
  }

  @GetMapping("/calendar/notes")
  String notes(@RequestParam(required = false) Long editNote,
      Authentication authentication, Model model) {
    UserAccount user = current.require(authentication);
    addNotesModel(model, editNote, editNote == null ? new NoteForm()
        : NoteForm.from(calendar.note(editNote, user)), user);
    return "calendar/notes";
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
        return "redirect:/calendar/notes";
      } catch (DomainValidationException exception) {
        errors.reject("note", exception.getMessage());
      }
    }
    addNotesModel(model, null, form, user);
    return "calendar/notes";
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
        return "redirect:/calendar/notes";
      } catch (DomainValidationException exception) {
        errors.reject("note", exception.getMessage());
      }
    }
    addNotesModel(model, id, form, user);
    return "calendar/notes";
  }

  @PostMapping("/notes/{id}/delete")
  String delete(@PathVariable long id, Authentication authentication,
      RedirectAttributes redirect) {
    calendar.deleteNote(id, current.require(authentication));
    redirect.addFlashAttribute("successMessage", "Nota eliminada correctamente.");
    return "redirect:/calendar/notes";
  }

  private void addNotesModel(Model model, Long editingNoteId, NoteForm form, UserAccount user) {
    model.addAttribute("pageTitle", "Notas personales");
    model.addAttribute("notes", calendar.notes(user));
    if (!model.containsAttribute("noteForm")) {
      model.addAttribute("noteForm", form);
    }
    model.addAttribute("editingNoteId", editingNoteId);
  }
}
