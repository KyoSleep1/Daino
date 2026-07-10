package com.daino.app.api;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.daino.app.domain.AcademicPeriod;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController @RequestMapping("/academic-periods")
public class AcademicPeriodController {
    private final DainoDatabaseService store; private final CurrentUser currentUser;
    public AcademicPeriodController(DainoDatabaseService store,CurrentUser currentUser){this.store=store;this.currentUser=currentUser;}
    @GetMapping public List<AcademicPeriod> periods(){return store.academicPeriods();}
    @GetMapping("/current") public AcademicPeriod current(){return store.currentAcademicPeriod();}
    @PostMapping("/generate") public List<AcademicPeriod> generate(@RequestParam int year){currentUser.requireAdmin();return store.generateAcademicPeriods(year);}
}
