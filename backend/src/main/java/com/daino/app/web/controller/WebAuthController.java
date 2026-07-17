package com.daino.app.web.controller;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.service.AcademicService;
import com.daino.app.service.AuthService;
import com.daino.app.web.form.RecoveryRequestForm;
import com.daino.app.web.form.RegistrationForm;
import com.daino.app.web.form.ResetPasswordForm;
import com.daino.app.web.form.VerificationForm;

@Controller
public class WebAuthController {
    private final AuthService auth;
    private final AcademicService academic;

    public WebAuthController(AuthService auth, AcademicService academic) {
        this.auth = auth;
        this.academic = academic;
    }

    @GetMapping("/login")
    String login(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                ? "redirect:/"
                : "auth/login";
    }

    @GetMapping("/register")
    String registration(Model model) {
        if (!model.containsAttribute("registrationForm")) {
            model.addAttribute("registrationForm", new RegistrationForm());
        }
        addRegistrationCatalogs(model);
        return "auth/register";
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute RegistrationForm registrationForm,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                auth.startRegistration(registrationForm.getName(), registrationForm.getEmail(),
                        registrationForm.getPassword(), registrationForm.getConfirmPassword(),
                        registrationForm.getFacultyId(), registrationForm.getGroupId());
            } catch (ApiException ex) {
                errors.reject("registration", ex.getMessage());
            }
        }
        if (errors.hasErrors()) {
            addRegistrationCatalogs(model);
            return "auth/register";
        }
        redirect.addAttribute("email", registrationForm.getEmail());
        return "redirect:/verification";
    }

    @GetMapping("/verification")
    String verification(@RequestParam(defaultValue = "") String email, Model model) {
        if (!model.containsAttribute("verificationForm")) {
            VerificationForm form = new VerificationForm();
            form.setEmail(email);
            model.addAttribute("verificationForm", form);
        }
        return "auth/verification";
    }

    @PostMapping("/verification")
    String verify(@Valid @ModelAttribute VerificationForm verificationForm,
            BindingResult errors, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                auth.verifyRegistration(verificationForm.getEmail(), verificationForm.getCode());
            } catch (ApiException ex) {
                errors.reject("verification", ex.getMessage());
            }
        }
        if (errors.hasErrors()) {
            return "auth/verification";
        }
        redirect.addFlashAttribute("successMessage", "Cuenta verificada. Ya puedes iniciar sesión.");
        return "redirect:/login";
    }

    @GetMapping("/recover-password")
    String recoverPassword(Model model) {
        if (!model.containsAttribute("recoveryRequestForm")) {
            model.addAttribute("recoveryRequestForm", new RecoveryRequestForm());
        }
        return "auth/recover-password";
    }

    @PostMapping("/recover-password")
    String requestRecovery(@Valid @ModelAttribute RecoveryRequestForm recoveryRequestForm,
            BindingResult errors, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "auth/recover-password";
        }
        try {
            auth.startPasswordRecovery(recoveryRequestForm.getEmail());
        } catch (ApiException ex) {
            errors.reject("recovery", ex.getMessage());
            return "auth/recover-password";
        }
        redirect.addFlashAttribute("infoMessage",
                "Si el correo está registrado, recibirás un código para restablecer tu contraseña.");
        redirect.addAttribute("email", recoveryRequestForm.getEmail());
        return "redirect:/reset-password";
    }

    @GetMapping("/reset-password")
    String resetPassword(@RequestParam(defaultValue = "") String email, Model model) {
        if (!model.containsAttribute("resetPasswordForm")) {
            ResetPasswordForm form = new ResetPasswordForm();
            form.setEmail(email);
            model.addAttribute("resetPasswordForm", form);
        }
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    String reset(@Valid @ModelAttribute ResetPasswordForm resetPasswordForm,
            BindingResult errors, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                auth.resetPassword(resetPasswordForm.getEmail(), resetPasswordForm.getCode(),
                        resetPasswordForm.getPassword(), resetPasswordForm.getConfirmPassword());
            } catch (ApiException ex) {
                errors.reject("reset", ex.getMessage());
            }
        }
        if (errors.hasErrors()) {
            return "auth/reset-password";
        }
        redirect.addFlashAttribute("successMessage",
                "Contraseña actualizada. Ya puedes iniciar sesión.");
        return "redirect:/login";
    }

    private void addRegistrationCatalogs(Model model) {
        model.addAttribute("faculties", academic.faculties().stream().filter(item -> item.isActive()).toList());
        model.addAttribute("groups", academic.studentGroups().stream().filter(item -> item.isActive()).toList());
    }
}
