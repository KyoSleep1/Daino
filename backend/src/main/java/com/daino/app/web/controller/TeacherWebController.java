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

import com.daino.app.application.teacher.TeacherApplicationService;
import com.daino.app.application.teacher.TeacherQueryRepository.TeacherFilter;
import com.daino.app.domain.DomainException;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRole;
import com.daino.app.web.CurrentWebUser;
import com.daino.app.web.form.TeacherProfileForm;

@Controller
public class TeacherWebController {
    private final TeacherApplicationService teachers;
    private final CurrentWebUser currentUser;

    public TeacherWebController(TeacherApplicationService teachers, CurrentWebUser currentUser) {
        this.teachers = teachers;
        this.currentUser = currentUser;
    }

    @GetMapping("/teachers")
    String list(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(defaultValue = "1") int page,
            Authentication authentication, Model model) {
        UserAccount actor = currentUser.require(authentication);
        TeacherFilter filter = new TeacherFilter(q, facultyId, subjectId, mine, page, 12);
        model.addAttribute("pageTitle", "Profesores");
        model.addAttribute("teachers", teachers.list(filter, actor));
        model.addAttribute("faculties", teachers.faculties());
        model.addAttribute("subjects", teachers.subjects());
        model.addAttribute("filter", filter);
        return "teachers/list";
    }

    @GetMapping("/teachers/{id}")
    String details(@PathVariable long id, Authentication authentication, Model model) {
        UserAccount actor = currentUser.require(authentication);
        model.addAttribute("pageTitle", "Perfil del profesor");
        model.addAttribute("teacher", teachers.details(id));
        model.addAttribute("canEditTeacher", actor.role() == UserRole.ADMIN
                || actor.role() == UserRole.TEACHER && actor.id() == id);
        if (actor.role() == UserRole.ADMIN) {
            model.addAttribute("offeringOptions", teachers.offerings());
        }
        return "teachers/details";
    }

    @GetMapping("/teachers/{id}/edit")
    String editForm(@PathVariable long id, Authentication authentication, Model model) {
        model.addAttribute("pageTitle", "Editar perfil del profesor");
        model.addAttribute("teacherForm", TeacherProfileForm.from(
                teachers.profileForEdit(id, currentUser.require(authentication))));
        model.addAttribute("teacherId", id);
        return "teachers/form";
    }

    @PostMapping("/teachers/{id}")
    String update(@PathVariable long id, @Valid @ModelAttribute("teacherForm") TeacherProfileForm form,
            BindingResult errors, Authentication authentication, Model model,
            RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                teachers.updateProfile(id, form.getName(), form.getAcademicArea(),
                        form.getBiography(), form.getContact(), currentUser.require(authentication));
                redirect.addFlashAttribute("successMessage", "Perfil actualizado correctamente.");
                return "redirect:/teachers/" + id;
            } catch (DomainException exception) {
                errors.reject("teacher", exception.getMessage());
            }
        }
        model.addAttribute("pageTitle", "Editar perfil del profesor");
        model.addAttribute("teacherId", id);
        return "teachers/form";
    }

    @PostMapping("/admin/teachers/{id}/offerings")
    String assignOffering(@PathVariable long id, @RequestParam long offeringId,
            Authentication authentication, RedirectAttributes redirect) {
        try {
            teachers.assignOffering(id, offeringId, currentUser.require(authentication));
            redirect.addFlashAttribute("successMessage", "Oferta académica asignada correctamente.");
        } catch (DomainException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/teachers/" + id;
    }
}
