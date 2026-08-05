package com.daino.app.auth.web;

import com.daino.app.auth.service.AuthService;
import com.daino.app.auth.service.RegistrationCatalogService;
import com.daino.app.shared.domain.DomainException;
import jakarta.servlet.http.HttpSession;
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

@Controller
public class WebAuthController {

  private final AuthService auth;
  private final RegistrationCatalogService registrationCatalog;

  public WebAuthController(AuthService auth, RegistrationCatalogService registrationCatalog) {
    this.auth = auth;
    this.registrationCatalog = registrationCatalog;
  }

  @ModelAttribute("mailEnabled")
  boolean mailEnabled() {
    return auth.mailEnabled();
  }

  @GetMapping("/login")
  String login(Authentication authentication, HttpSession session, Model model,
      @RequestParam(required = false) String error) {
    model.addAttribute("loginError", error != null);
    return authentication != null && authentication.isAuthenticated()
        ? "redirect:/"
        : loginView(session, model);
  }

  private String loginView(HttpSession session, Model model) {
    Object email = session.getAttribute(com.daino.app.config.SecurityConfig.LOGIN_EMAIL_ATTRIBUTE);
    if (email instanceof String value && !value.isBlank()) {
      model.addAttribute("loginEmail", value);
      session.removeAttribute(com.daino.app.config.SecurityConfig.LOGIN_EMAIL_ATTRIBUTE);
    }
    return "auth/login";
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
            registrationForm.getFacultyId(), registrationForm.getGroup());
      } catch (DomainException ex) {
        rejectRegistration(errors, ex.getMessage());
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
      } catch (DomainException ex) {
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
    } catch (DomainException ex) {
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
      } catch (DomainException ex) {
        rejectPasswordReset(errors, ex.getMessage());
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
    model.addAttribute("faculties", registrationCatalog.activeFaculties());
    model.addAttribute("groups", registrationCatalog.activeGroups());
  }

  private void rejectRegistration(BindingResult errors, String message) {
    String value = message == null ? "No fue posible crear la cuenta." : message;
    String lower = value.toLowerCase(java.util.Locale.forLanguageTag("es-MX"));
    if (lower.contains("no coinciden")) {
      errors.rejectValue("confirmPassword", "registration.confirmPassword", value);
    } else if (lower.contains("contraseña")) {
      errors.rejectValue("password", "registration.password", value);
    } else if (lower.contains("nombre")) {
      errors.rejectValue("name", "registration.name", value);
    } else if (lower.contains("correo") || lower.contains("matrícula")) {
      errors.rejectValue("email", "registration.email", value);
    } else if (lower.contains("carrera")) {
      errors.rejectValue("facultyId", "registration.faculty", value);
    } else if (lower.contains("grupo")) {
      errors.rejectValue("group", "registration.group", value);
    } else {
      errors.reject("registration", value);
    }
  }

  private void rejectPasswordReset(BindingResult errors, String message) {
    String value = message == null ? "No fue posible restablecer la contraseña." : message;
    String lower = value.toLowerCase(java.util.Locale.forLanguageTag("es-MX"));
    if (lower.contains("no coinciden")) {
      errors.rejectValue("confirmPassword", "reset.confirmPassword", value);
    } else if (lower.contains("contraseña")) {
      errors.rejectValue("password", "reset.password", value);
    } else if (lower.contains("código")) {
      errors.rejectValue("code", "reset.code", value);
    } else if (lower.contains("correo")) {
      errors.rejectValue("email", "reset.email", value);
    } else {
      errors.reject("reset", value);
    }
  }
}
