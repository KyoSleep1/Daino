package com.daino.app.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.BootstrapResponse;
import com.daino.app.api.dto.UserDto;
import com.daino.app.domain.User;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/bootstrap")
public class BootstrapController {

    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public BootstrapController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping
    public BootstrapResponse bootstrap() {
        User user = store.authenticatedUser(currentUser.get().id());
        boolean admin = user.role().name().equals("admin");
        return new BootstrapResponse(
                store.careers(),
                admin ? store.users().stream().map(UserDto::from).toList() : java.util.List.of(UserDto.from(user)),
                store.teachers(),
                store.subjects(),
                store.groups(),
                admin ? store.enrollments() : user.role().name().equals("student") ? store.enrollmentsForStudent(user.id()) : java.util.List.of(),
                store.visibleGroupCalendars(user.role(), user.id()),
                store.notesForUser(user.id()),
                store.faculties(),
                store.notificationsForUser(user.id()));
    }

    @GetMapping("/catalog")
    public BootstrapResponse catalog() {
        return new BootstrapResponse(store.careers(), java.util.List.of(), store.teachers(), store.subjects(), store.groups(),
                java.util.List.of(), java.util.List.of(), java.util.List.of(), store.faculties(), java.util.List.of());
    }
}
