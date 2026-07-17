package com.daino.app.web.advice;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.daino.app.domain.DomainAccessDeniedException;
import com.daino.app.domain.DomainNotFoundException;

@ControllerAdvice(basePackages = "com.daino.app.web.controller")
public class WebDomainExceptionAdvice {

    @ExceptionHandler(DomainNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    String notFound(DomainNotFoundException exception, Model model) {
        model.addAttribute("message", exception.getMessage());
        return "error/404";
    }

    @ExceptionHandler(DomainAccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    String forbidden(DomainAccessDeniedException exception, Model model) {
        model.addAttribute("message", exception.getMessage());
        return "error/403";
    }
}
