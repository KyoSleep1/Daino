package com.daino.app.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.BootstrapResponse;
import com.daino.app.api.dto.UserDto;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/bootstrap")
public class BootstrapController {

    private final DainoDatabaseService store;

    public BootstrapController(DainoDatabaseService store) {
        this.store = store;
    }

    @GetMapping
    public BootstrapResponse bootstrap() {
        return new BootstrapResponse(
                store.careers(),
                store.users().stream().map(UserDto::from).toList(),
                store.teachers(),
                store.subjects(),
                store.groups(),
                store.enrollments(),
                store.groupCalendars(),
                store.notes(),
                store.faculties(),
                store.notifications());
    }
}
