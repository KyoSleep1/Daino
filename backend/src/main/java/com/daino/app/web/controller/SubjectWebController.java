package com.daino.app.web.controller;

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

import com.daino.app.application.subject.SubjectApplicationService;
import com.daino.app.application.subject.SubjectQueryRepository.SubjectFilter;
import com.daino.app.domain.DomainException;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.web.CurrentWebUser;
import com.daino.app.web.form.SubjectForm;

@Controller
public class SubjectWebController {
    private final SubjectApplicationService subjects;
    private final CurrentWebUser currentUser;

    public SubjectWebController(SubjectApplicationService subjects, CurrentWebUser currentUser) {
        this.subjects = subjects;
        this.currentUser = currentUser;
    }

    @GetMapping("/subjects")
    String list(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(defaultValue = "1") int page,
            Authentication authentication, Model model) {
        UserAccount user = currentUser.require(authentication);
        SubjectFilter filter = new SubjectFilter(q, facultyId, mine, page, 12);
        model.addAttribute("pageTitle", "Materias");
        model.addAttribute("subjects", subjects.list(filter, user));
        model.addAttribute("faculties", subjects.faculties());
        model.addAttribute("filter", filter);
        return "subjects/list";
    }

    @GetMapping("/subjects/{id}")
    String details(@PathVariable long id, Model model) {
        model.addAttribute("pageTitle", "Detalle de materia");
        model.addAttribute("subject", subjects.details(id));
        return "subjects/details";
    }

    @GetMapping("/admin/subjects/new")
    String createForm(Authentication authentication, Model model) {
        requireActor(authentication);
        model.addAttribute("pageTitle", "Nueva materia");
        model.addAttribute("subjectForm", new SubjectForm());
        model.addAttribute("editing", false);
        return "subjects/form";
    }

    @PostMapping("/admin/subjects")
    String create(@Valid @ModelAttribute SubjectForm subjectForm, BindingResult errors,
            Authentication authentication, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                long id = subjects.create(subjectForm.getName(), subjectForm.getCode(),
                        subjectForm.getCredits(), subjectForm.getDescription(),
                        requireActor(authentication)).id();
                redirect.addFlashAttribute("successMessage", "Materia creada correctamente.");
                return "redirect:/subjects/" + id;
            } catch (DomainException exception) {
                errors.reject("subject", exception.getMessage());
            }
        }
        model.addAttribute("pageTitle", "Nueva materia");
        model.addAttribute("editing", false);
        return "subjects/form";
    }

    @GetMapping("/admin/subjects/{id}/edit")
    String editForm(@PathVariable long id, Authentication authentication, Model model) {
        model.addAttribute("pageTitle", "Editar materia");
        model.addAttribute("subjectForm", SubjectForm.from(
                subjects.subjectForEdit(id, requireActor(authentication))));
        model.addAttribute("editing", true);
        model.addAttribute("subjectId", id);
        return "subjects/form";
    }

    @PostMapping("/admin/subjects/{id}")
    String update(@PathVariable long id, @Valid @ModelAttribute SubjectForm subjectForm,
            BindingResult errors, Authentication authentication, Model model,
            RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                subjects.update(id, subjectForm.getName(), subjectForm.getCode(),
                        subjectForm.getCredits(), subjectForm.getDescription(), subjectForm.isActive(),
                        requireActor(authentication));
                redirect.addFlashAttribute("successMessage", "Materia actualizada correctamente.");
                return "redirect:/subjects/" + id;
            } catch (DomainException exception) {
                errors.reject("subject", exception.getMessage());
            }
        }
        model.addAttribute("pageTitle", "Editar materia");
        model.addAttribute("editing", true);
        model.addAttribute("subjectId", id);
        return "subjects/form";
    }

    @PostMapping("/admin/subjects/{id}/delete")
    String delete(@PathVariable long id, Authentication authentication,
            RedirectAttributes redirect) {
        try {
            subjects.delete(id, requireActor(authentication));
            redirect.addFlashAttribute("successMessage", "Materia eliminada correctamente.");
        } catch (DomainException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/subjects";
    }

    private UserAccount requireActor(Authentication authentication) {
        return currentUser.require(authentication);
    }
}
