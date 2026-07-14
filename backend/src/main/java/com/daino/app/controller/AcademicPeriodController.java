package com.daino.app.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.daino.app.model.AcademicPeriod;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.AcademicService;

@RestController @RequestMapping("/academic-periods")
public class AcademicPeriodController {
    private final AcademicService academicService; private final CurrentUser currentUser;
    public AcademicPeriodController(AcademicService academicService,CurrentUser currentUser){this.academicService=academicService;this.currentUser=currentUser;}
    @GetMapping public List<AcademicPeriod> periods(){return academicService.academicPeriods();}
    @GetMapping("/current") public AcademicPeriod current(){return academicService.currentAcademicPeriod();}
    @PostMapping("/generate") public List<AcademicPeriod> generate(@RequestParam int year){currentUser.requireAdmin();return academicService.generateAcademicPeriods(year);}
}
