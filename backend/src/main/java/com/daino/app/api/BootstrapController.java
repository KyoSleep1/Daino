package com.daino.app.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.BootstrapResponse;
import com.daino.app.api.dto.UserDto;
import com.daino.app.domain.Role;
import com.daino.app.domain.User;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/bootstrap")
public class BootstrapController {
    private final DainoDatabaseService store;
    private final CurrentUser currentUser;
    public BootstrapController(DainoDatabaseService store, CurrentUser currentUser) { this.store = store; this.currentUser = currentUser; }

    @GetMapping
    public BootstrapResponse bootstrap() { return response(currentUser.get().id(), currentUser.get().role()); }

    @GetMapping("/catalog")
    public BootstrapResponse catalog() {
        return new BootstrapResponse(List.of(), List.of(), store.subjects(), List.of(), store.studentGroups(), List.of(), List.of(), List.of(), store.faculties(), store.academicPeriods(), store.currentAcademicPeriod(), store.registrationEnabled(), List.of());
    }

    private BootstrapResponse response(long userId, Role role) {
        User user = store.authenticatedUser(userId);
        return new BootstrapResponse(role == Role.admin ? store.usersExcept(userId).stream().map(UserDto::from).toList() : List.of(UserDto.from(user)),
                store.teachers(), store.subjects(), store.courseOfferings(role, userId, null, null, null, null, null), store.studentGroups(),
                role == Role.admin ? store.enrollments() : role == Role.student ? store.enrollmentsForStudent(userId) : List.of(),
                store.visibleSchedules(role, userId), store.notesForUser(userId), store.faculties(), store.academicPeriods(), store.currentAcademicPeriod(), store.registrationEnabled(), store.notificationsForUser(userId));
    }
}
