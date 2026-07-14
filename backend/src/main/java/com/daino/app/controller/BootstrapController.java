package com.daino.app.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.controller.dto.BootstrapResponse;
import com.daino.app.controller.dto.UserDto;
import com.daino.app.model.Role;
import com.daino.app.model.User;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.AcademicService;
import com.daino.app.service.NotificationService;
import com.daino.app.service.ScheduleService;
import com.daino.app.service.SettingsService;
import com.daino.app.service.UserNoteService;
import com.daino.app.service.UserService;

@RestController
@RequestMapping("/bootstrap")
public class BootstrapController {
    private final UserService users;
    private final AcademicService academic;
    private final ScheduleService schedules;
    private final UserNoteService notes;
    private final NotificationService notifications;
    private final SettingsService settings;
    private final CurrentUser currentUser;

    public BootstrapController(UserService users, AcademicService academic, ScheduleService schedules,
            UserNoteService notes, NotificationService notifications, SettingsService settings,
            CurrentUser currentUser) {
        this.users = users;
        this.academic = academic;
        this.schedules = schedules;
        this.notes = notes;
        this.notifications = notifications;
        this.settings = settings;
        this.currentUser = currentUser;
    }

    @GetMapping
    public BootstrapResponse bootstrap() { return response(currentUser.get().id(), currentUser.get().role()); }

    @GetMapping("/catalog")
    public BootstrapResponse catalog() {
        return new BootstrapResponse(List.of(), List.of(), academic.subjects(), List.of(),
                academic.studentGroups(), List.of(), List.of(), List.of(), academic.faculties(),
                academic.academicPeriods(), academic.currentAcademicPeriod(),
                settings.registrationEnabled(), List.of());
    }

    private BootstrapResponse response(long userId, Role role) {
        User user = users.authenticatedUser(userId);
        return new BootstrapResponse(
                role == Role.admin
                        ? users.usersExcept(userId).stream().map(UserDto::from).toList()
                        : List.of(UserDto.from(user)),
                users.teachers(), academic.subjects(),
                academic.courseOfferings(role, userId, null, null, null, null, null),
                academic.studentGroups(),
                role == Role.admin ? academic.enrollments()
                        : role == Role.student ? academic.enrollmentsForStudent(userId) : List.of(),
                schedules.visibleSchedules(role, userId), notes.notesForUser(userId), academic.faculties(),
                academic.academicPeriods(), academic.currentAcademicPeriod(), settings.registrationEnabled(),
                notifications.notificationsForUser(userId));
    }
}
