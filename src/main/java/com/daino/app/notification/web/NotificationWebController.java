package com.daino.app.notification.web;

import com.daino.app.notification.service.NotificationApplicationService;
import com.daino.app.shared.domain.DomainException;
import com.daino.app.shared.web.CurrentWebUser;
import com.daino.app.notification.web.NotificationForm;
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
public class NotificationWebController {

  private final NotificationApplicationService notifications;
  private final CurrentWebUser current;

  public NotificationWebController(NotificationApplicationService notifications,
      CurrentWebUser current) {
    this.notifications = notifications;
    this.current = current;
  }

  @GetMapping("/notifications")
  String list(@RequestParam(defaultValue = "1") int page, Authentication auth, Model model) {
    var actor = current.require(auth);
    model.addAttribute("pageTitle", "Notificaciones");
    model.addAttribute("notifications", notifications.list(actor, page));
    model.addAttribute("canPublishNotifications", notifications.canPublish(actor));
    return "notifications/list";
  }

  @GetMapping("/notifications/{id}")
  String details(@PathVariable long id, Authentication auth, Model model) {
    model.addAttribute("pageTitle", "Notificación");
    model.addAttribute("notification", notifications.details(id, current.require(auth)));
    return "notifications/details";
  }

  @PostMapping("/notifications/{id}/read")
  String read(@PathVariable long id, Authentication auth) {
    notifications.markRead(id, current.require(auth));
    return "redirect:/notifications/" + id;
  }

  @PostMapping("/notifications/read-all")
  String readAll(Authentication auth, RedirectAttributes redirect) {
    notifications.markAllRead(current.require(auth));
    redirect.addFlashAttribute("successMessage",
        "Todas las notificaciones se marcaron como leídas.");
    return "redirect:/notifications";
  }

  @GetMapping({"/notifications/new", "/admin/notifications/new"})
  String createForm(Authentication auth, Model model) {
    addFormModel(model, current.require(auth), new NotificationForm());
    return "notifications/form";
  }

  @PostMapping({"/notifications", "/admin/notifications"})
  String create(@Valid @ModelAttribute NotificationForm notificationForm, BindingResult errors,
      Authentication auth, Model model, RedirectAttributes redirect) {
    var actor = current.require(auth);
    if (!errors.hasErrors()) {
      try {
        notifications.create(notificationForm.getTitle(), notificationForm.getMessage(),
            notificationForm.getType(), notificationForm.getTargetType(),
            targetValue(notificationForm), actor);
        redirect.addFlashAttribute("successMessage", "Notificación enviada correctamente.");
        return "redirect:/notifications";
      } catch (DomainException ex) {
        errors.reject("notification", ex.getMessage());
      }
    }
    addFormModel(model, actor, notificationForm);
    return "notifications/form";
  }

  private String targetValue(NotificationForm form) {
    return switch (form.getTargetType()) {
      case "all" -> null;
      case "role" -> form.getRoleValue();
      case "faculty" -> string(form.getFacultyId());
      case "group" -> string(form.getGroupId());
      case "user" -> string(form.getUserId());
      default -> null;
    };
  }

  private String string(Long value) {
    return value == null ? null : value.toString();
  }

  private void addFormModel(Model model, com.daino.app.user.domain.account.UserAccount actor,
      NotificationForm form) {
    model.addAttribute("pageTitle", "Nueva notificación");
    model.addAttribute("notificationForm", form);
    boolean administrator = actor.role()
        == com.daino.app.user.domain.account.UserRole.ADMIN;
    model.addAttribute("publisherIsAdmin", administrator);
    model.addAttribute("users", administrator ? notifications.users(actor) : java.util.List.of());
    model.addAttribute("faculties",
        administrator ? notifications.faculties(actor) : java.util.List.of());
    model.addAttribute("groups", notifications.groups(actor));
  }
}
