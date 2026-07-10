package com.daino.app.api;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.daino.app.api.dto.CalendarResponse;
import com.daino.app.domain.GroupCalendar;
import com.daino.app.domain.Role;
import com.daino.app.domain.UserNote;
import com.daino.app.security.AuthenticatedUser;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
public class CalendarController {

    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public CalendarController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping("/calendar")
    public CalendarResponse calendar() {
        AuthenticatedUser user = currentUser.get();
        return new CalendarResponse(store.notesForUser(user.id()), store.visibleGroupCalendars(user.role(), user.id()));
    }

    @GetMapping("/groups/{groupId}/calendar")
    public GroupCalendar groupCalendar(@PathVariable long groupId) {
        AuthenticatedUser user = currentUser.get();
        return store.groupCalendar(groupId, user.id(), user.role());
    }

    @PostMapping(value = "/groups/{groupId}/calendar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GroupCalendar uploadGroupCalendar(@PathVariable long groupId, @RequestParam MultipartFile file) throws java.io.IOException {
        AuthenticatedUser user = currentUser.requireAdmin();
        return store.uploadGroupCalendar(groupId, file.getBytes(), file.getOriginalFilename(), user.id(), user.role());
    }

    @GetMapping("/notes")
    public List<UserNote> notes() {
        return store.notesForUser(currentUser.get().id());
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public UserNote createNote(@Valid @RequestBody NoteRequest request) {
        return store.createNote(currentUser.get().id(), request.title(), request.date(), request.time(), request.info());
    }

    @PutMapping("/notes/{id}")
    public UserNote updateNote(@PathVariable long id, @Valid @RequestBody NoteRequest request) {
        return store.updateNote(id, currentUser.get().id(), request.title(), request.date(), request.time(), request.info());
    }

    @DeleteMapping("/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(@PathVariable long id) {
        store.deleteNote(id, currentUser.get().id());
    }

    public record NoteRequest(
            @NotBlank String title,
            @NotNull LocalDate date,
            @DateTimeFormat(pattern = "HH:mm") LocalTime time,
            String info) {
    }
}
