package com.daino.app.user.web.account;

import com.daino.app.user.service.account.ProfileService;
import com.daino.app.shared.domain.DomainException;
import com.daino.app.shared.web.CurrentWebUser;
import com.daino.app.user.web.account.PasswordChangeForm;
import com.daino.app.user.web.account.ProfileNameForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

  private final ProfileService profiles;
  private final CurrentWebUser current;

  public ProfileController(ProfileService profiles, CurrentWebUser current) {
    this.profiles = profiles;
    this.current = current;
  }

  @GetMapping("/profile")
  String profile(Authentication auth, Model model) {
    long id = current.require(auth).id();
    model.addAttribute("pageTitle", "Mi cuenta");
    model.addAttribute("profile", profiles.profile(id));
    if (!model.containsAttribute("profileNameForm")) {
      ProfileNameForm f = new ProfileNameForm();
      f.setName(profiles.profile(id).name());
      model.addAttribute("profileNameForm", f);
    }
    if (!model.containsAttribute("passwordChangeForm")) {
      model.addAttribute("passwordChangeForm", new PasswordChangeForm());
    }
    return "profile/index";
  }

  @PostMapping("/profile")
  String updateName(@Valid @ModelAttribute ProfileNameForm profileNameForm, BindingResult errors,
      Authentication auth, Model model, RedirectAttributes redirect) {
    long id = current.require(auth).id();
    if (!errors.hasErrors()) {
      try {
        profiles.updateName(id, profileNameForm.getName());
        redirect.addFlashAttribute("successMessage", "Perfil actualizado.");
        return "redirect:/profile";
      } catch (DomainException ex) {
        errors.reject("profile", ex.getMessage());
      }
    }
    model.addAttribute("pageTitle", "Mi cuenta");
    model.addAttribute("profile", profiles.profile(id));
    model.addAttribute("passwordChangeForm", new PasswordChangeForm());
    return "profile/index";
  }

  @PostMapping("/profile/password")
  String password(@Valid @ModelAttribute PasswordChangeForm passwordChangeForm,
      BindingResult errors, Authentication auth, Model model, RedirectAttributes redirect) {
    long id = current.require(auth).id();
    if (!errors.hasErrors()) {
      try {
        profiles.changePassword(id, passwordChangeForm.getCurrentPassword(),
            passwordChangeForm.getPassword(), passwordChangeForm.getConfirmation());
        redirect.addFlashAttribute("successMessage", "Contraseña actualizada.");
        return "redirect:/profile";
      } catch (DomainException ex) {
        String message = ex.getMessage();
        if (message != null && message.contains("actual")) {
          errors.rejectValue("currentPassword", "password.current", message);
        } else if (message != null && message.contains("no coinciden")) {
          errors.rejectValue("confirmation", "password.confirmation", message);
        } else {
          errors.rejectValue("password", "password.new", message);
        }
      }
    }
    model.addAttribute("pageTitle", "Mi cuenta");
    model.addAttribute("profile", profiles.profile(id));
    ProfileNameForm name = new ProfileNameForm();
    name.setName(profiles.profile(id).name());
    model.addAttribute("profileNameForm", name);
    return "profile/index";
  }
}
