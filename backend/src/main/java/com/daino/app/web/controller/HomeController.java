package com.daino.app.web.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.daino.app.application.home.HomeQueryService;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.web.CurrentWebUser;

@Controller
public class HomeController {
    private final CurrentWebUser currentUser;
    private final HomeQueryService home;

    public HomeController(CurrentWebUser currentUser, HomeQueryService home) {
        this.currentUser = currentUser;
        this.home = home;
    }

    @GetMapping({ "/", "/home" })
    String home(Authentication authentication, Model model) {
        UserAccount user = currentUser.require(authentication);
        model.addAttribute("pageTitle", "Inicio");
        model.addAttribute("home", home.homeFor(user));
        return "home/index";
    }
}
