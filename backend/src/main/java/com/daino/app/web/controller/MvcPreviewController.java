package com.daino.app.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MvcPreviewController {

    @GetMapping("/")
    public String preview(Model model) {
        model.addAttribute("pageTitle", "Base MVC");
        model.addAttribute("currentUserName", "Ana Perez");
        model.addAttribute("currentUserInitials", "AP");
        model.addAttribute("currentUserRole", "Alumno");
        model.addAttribute("unreadNotifications", 2);
        return "home/preview";
    }
}
