package com.daino.app.user.web.account;

import com.daino.app.user.domain.repository.UserAdministrationRepository.UserFilter;
import com.daino.app.user.service.account.UserAdministrationService;
import com.daino.app.shared.domain.DomainException;
import com.daino.app.user.domain.account.UserRole;
import com.daino.app.shared.web.CurrentWebUser;
import com.daino.app.user.web.account.UserForm;
import jakarta.validation.Valid;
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
public class UserAdministrationController {

  private final UserAdministrationService users;
  private final CurrentWebUser current;

  public UserAdministrationController(UserAdministrationService users, CurrentWebUser current) {
    this.users = users;
    this.current = current;
  }

  @GetMapping("/admin/users")
  String list(@RequestParam(defaultValue = "") String q,
      @RequestParam(required = false) UserRole role, @RequestParam(required = false) Boolean active,
      @RequestParam(defaultValue = "1") int page, Authentication auth, Model model) {
    var actor = current.require(auth);
    var filter = new UserFilter(q, role, active, page, 15);
    model.addAttribute("pageTitle", "Usuarios");
    model.addAttribute("users", users.list(filter, actor));
    model.addAttribute("filter", filter);
    return "users/list";
  }

  @GetMapping("/admin/users/new")
  String createForm(Authentication auth, Model model) {
    addFormModel(model, current.require(auth), new UserForm(), false, null);
    return "users/form";
  }

  @PostMapping("/admin/users")
  String create(@Valid @ModelAttribute("userForm") UserForm form, BindingResult errors,
      Authentication auth, Model model, RedirectAttributes redirect) {
    var actor = current.require(auth);
    if (!errors.hasErrors()) {
      try {
        long id = users.create(form.getName(), form.getEmail(), form.getRole(), form.getPassword(),
            form.getFacultyId(), form.getGroupId(), form.getAcademicArea(), actor);
        redirect.addFlashAttribute("successMessage", "Usuario creado correctamente.");
        return "redirect:/admin/users/" + id + "/edit";
      } catch (DomainException ex) {
        rejectUser(errors, ex.getMessage());
      }
    }
    addFormModel(model, actor, form, false, null);
    return "users/form";
  }

  @GetMapping("/admin/users/{id}/edit")
  String edit(@PathVariable long id, Authentication auth, Model model) {
    var actor = current.require(auth);
    addFormModel(model, actor, UserForm.from(users.details(id, actor)), true, id);
    return "users/form";
  }

  @PostMapping("/admin/users/{id}")
  String update(@PathVariable long id, @Valid @ModelAttribute("userForm") UserForm form,
      BindingResult errors, Authentication auth, Model model, RedirectAttributes redirect) {
    var actor = current.require(auth);
    if (!errors.hasErrors()) {
      try {
        users.update(id, form.getName(), form.getEmail(), form.getRole(), form.isActive(),
            form.getPassword(), form.getFacultyId(), form.getGroupId(), form.getAcademicArea(),
            actor);
        redirect.addFlashAttribute("successMessage", "Usuario actualizado correctamente.");
        return "redirect:/admin/users";
      } catch (DomainException ex) {
        rejectUser(errors, ex.getMessage());
      }
    }
    addFormModel(model, actor, form, true, id);
    return "users/form";
  }

  @PostMapping("/admin/users/{id}/delete")
  String delete(@PathVariable long id, Authentication auth, RedirectAttributes redirect) {
    try {
      users.delete(id, current.require(auth));
      redirect.addFlashAttribute("successMessage", "Usuario eliminado correctamente.");
    } catch (DomainException ex) {
      redirect.addFlashAttribute("errorMessage", ex.getMessage());
    }
    return "redirect:/admin/users";
  }

  private void addFormModel(Model model, com.daino.app.user.domain.account.UserAccount actor, UserForm form,
      boolean editing, Long id) {
    model.addAttribute("pageTitle", editing ? "Editar usuario" : "Nuevo usuario");
    model.addAttribute("userForm", form);
    model.addAttribute("editing", editing);
    model.addAttribute("userId", id);
    model.addAttribute("faculties", users.faculties(actor));
    model.addAttribute("groups", users.groups(actor));
  }

  private void rejectUser(BindingResult errors, String message) {
    String value = message == null ? "No se pudo guardar el usuario." : message;
    String lower = value.toLowerCase(java.util.Locale.forLanguageTag("es-MX"));
    if (lower.contains("contraseña")) {
      errors.rejectValue("password", "user.password", value);
    } else if (lower.contains("correo")) {
      errors.rejectValue("email", "user.email", value);
    } else if (lower.contains("nombre")) {
      errors.rejectValue("name", "user.name", value);
    } else if (lower.contains("grupo")) {
      errors.rejectValue("groupId", "user.group", value);
    } else if (lower.contains("facultad")) {
      errors.rejectValue("facultyId", "user.faculty", value);
    } else if (lower.contains("área")) {
      errors.rejectValue("academicArea", "user.academicArea", value);
    } else {
      errors.reject("user", value);
    }
  }
}
