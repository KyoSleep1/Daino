package com.daino.app.web.advice;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

import com.daino.app.domain.user.UserAccount;
import com.daino.app.application.notification.NotificationApplicationService;
import com.daino.app.web.CurrentWebUser;

@ControllerAdvice(basePackages = "com.daino.app.web.controller")
public class WebModelAdvice {
    private final CurrentWebUser currentUser;
    private final NotificationApplicationService notifications;

    public WebModelAdvice(CurrentWebUser currentUser, NotificationApplicationService notifications) {
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    @ModelAttribute
    void sharedModel(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            return;
        }
        UserAccount user = currentUser.require(authentication);
        model.addAttribute("currentUserName", user.name().value());
        model.addAttribute("currentUserInitials", initials(user.name().value()));
        model.addAttribute("currentUserRole", roleLabel(user));
        model.addAttribute("isAdmin", user.role().name().equals("ADMIN"));
        model.addAttribute("isTeacher", user.role().name().equals("TEACHER"));
        model.addAttribute("isStudent", user.role().name().equals("STUDENT"));
        model.addAttribute("unreadNotifications", notifications.unreadCount(user.id()));
    }

    private String initials(String name) {
        String[] words = name.split(" ");
        return words.length == 1
                ? words[0].substring(0, Math.min(2, words[0].length())).toUpperCase()
                : (words[0].substring(0, 1) + words[words.length - 1].substring(0, 1)).toUpperCase();
    }

    private String roleLabel(UserAccount user) {
        return switch (user.role()) {
            case ADMIN -> "Administrador";
            case TEACHER -> "Profesor";
            case STUDENT -> "Alumno";
        };
    }
}
