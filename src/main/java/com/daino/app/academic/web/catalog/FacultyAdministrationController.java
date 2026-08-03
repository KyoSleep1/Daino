package com.daino.app.academic.web.catalog;

import com.daino.app.academic.service.catalog.FacultyAdministrationService;
import com.daino.app.shared.domain.DomainException;
import com.daino.app.shared.web.CurrentWebUser;
import com.daino.app.academic.web.catalog.FacultyForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class FacultyAdministrationController {

  private final FacultyAdministrationService faculties;
  private final CurrentWebUser current;

  public FacultyAdministrationController(FacultyAdministrationService faculties,
      CurrentWebUser current) {
    this.faculties = faculties;
    this.current = current;
  }

  @GetMapping("/admin/faculties")
  String list(Authentication auth, Model model) {
    model.addAttribute("pageTitle", "Facultades");
    model.addAttribute("faculties", faculties.list(current.require(auth)));
    return "faculties/list";
  }

  @GetMapping("/admin/faculties/new")
  String createForm(Model model) {
    formModel(model, new FacultyForm(), false, null);
    return "faculties/form";
  }

  @PostMapping("/admin/faculties")
  String create(@Valid @ModelAttribute FacultyForm facultyForm, BindingResult errors,
      Authentication auth, Model model, RedirectAttributes redirect) {
    if (!errors.hasErrors()) {
      try {
        faculties.create(facultyForm.getName(), facultyForm.getAcronym(), current.require(auth));
        redirect.addFlashAttribute("successMessage", "Facultad creada con sus 45 grupos.");
        return "redirect:/admin/faculties";
      } catch (DomainException ex) {
        errors.reject("faculty", ex.getMessage());
      }
    }
    formModel(model, facultyForm, false, null);
    return "faculties/form";
  }

  @GetMapping("/admin/faculties/{id}/edit")
  String edit(@PathVariable long id, Authentication auth, Model model) {
    formModel(model, FacultyForm.from(faculties.details(id, current.require(auth))), true, id);
    return "faculties/form";
  }

  @PostMapping("/admin/faculties/{id}")
  String update(@PathVariable long id, @Valid @ModelAttribute FacultyForm facultyForm,
      BindingResult errors, Authentication auth, Model model, RedirectAttributes redirect) {
    if (!errors.hasErrors()) {
      try {
        faculties.update(id, facultyForm.getName(), facultyForm.getAcronym(),
            facultyForm.isActive(), current.require(auth));
        redirect.addFlashAttribute("successMessage", "Facultad actualizada.");
        return "redirect:/admin/faculties";
      } catch (DomainException ex) {
        errors.reject("faculty", ex.getMessage());
      }
    }
    formModel(model, facultyForm, true, id);
    return "faculties/form";
  }

  private void formModel(Model model, FacultyForm form, boolean editing, Long id) {
    model.addAttribute("pageTitle", editing ? "Editar facultad" : "Nueva facultad");
    model.addAttribute("facultyForm", form);
    model.addAttribute("editing", editing);
    model.addAttribute("facultyId", id);
  }
}
