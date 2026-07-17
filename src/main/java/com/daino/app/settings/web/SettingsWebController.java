package com.daino.app.settings.web;

import com.daino.app.settings.service.ApplicationSettingsService;
import com.daino.app.shared.web.CurrentWebUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsWebController {

  private final ApplicationSettingsService settings;
  private final CurrentWebUser current;

  public SettingsWebController(ApplicationSettingsService settings, CurrentWebUser current) {
    this.settings = settings;
    this.current = current;
  }

  @GetMapping("/admin/settings")
  String settings(Authentication auth, Model model) {
    model.addAttribute("pageTitle", "Configuración");
    model.addAttribute("settings", settings.current(current.require(auth)));
    return "settings/index";
  }

  @PostMapping("/admin/settings")
  String update(@RequestParam(defaultValue = "false") boolean registrationEnabled,
      Authentication auth, RedirectAttributes redirect) {
    settings.updateStudentRegistration(registrationEnabled, current.require(auth));
    redirect.addFlashAttribute("successMessage", "Configuración guardada.");
    return "redirect:/admin/settings";
  }
}
