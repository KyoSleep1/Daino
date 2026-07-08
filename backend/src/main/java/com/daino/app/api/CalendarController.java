package com.daino.app.api;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.api.dto.CalendarResponse;
import com.daino.app.domain.CalendarEvent;
import com.daino.app.domain.EventType;
import com.daino.app.domain.Role;
import com.daino.app.domain.UserNote;
import com.daino.app.store.DainoStore;

@RestController
@RequestMapping("/api")
public class CalendarController {

    private final DainoStore store;

    public CalendarController(DainoStore store) {
        this.store = store;
    }

    @GetMapping("/calendar")
    public CalendarResponse calendar(@RequestParam Role role, @RequestParam Long userId) {
        return new CalendarResponse(store.visibleEvents(role, userId), store.notesForUser(userId));
    }

    @GetMapping("/events")
    public List<CalendarEvent> events(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) EventType type) {
        List<CalendarEvent> source = role == null ? store.events() : store.visibleEvents(role, userId);
        return source.stream()
                .filter(event -> type == null || event.type() == type)
                .toList();
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEvent createEvent(@Valid @RequestBody EventRequest request) {
        return store.createEvent(request.type(), request.title(), request.date(), request.time(), request.groupId(),
                request.room(), request.actorId(), request.actorRole());
    }

    @PutMapping("/events/{id}")
    public CalendarEvent updateEvent(@PathVariable long id, @Valid @RequestBody EventRequest request) {
        return store.updateEvent(id, request.type(), request.title(), request.date(), request.time(), request.groupId(),
                request.room(), request.actorId(), request.actorRole());
    }

    @DeleteMapping("/events/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(@PathVariable long id, @RequestParam long actorId, @RequestParam Role actorRole) {
        store.deleteEvent(id, actorId, actorRole);
    }

    @GetMapping("/notes")
    public List<UserNote> notes(@RequestParam long userId) {
        return store.notesForUser(userId);
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public UserNote createNote(@Valid @RequestBody NoteRequest request) {
        return store.createNote(request.userId(), request.title(), request.date(), request.time(), request.info());
    }

    @PutMapping("/notes/{id}")
    public UserNote updateNote(@PathVariable long id, @Valid @RequestBody NoteRequest request) {
        return store.updateNote(id, request.userId(), request.title(), request.date(), request.time(), request.info());
    }

    @DeleteMapping("/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(@PathVariable long id, @RequestParam long userId) {
        store.deleteNote(id, userId);
    }

    public record EventRequest(
            @NotNull EventType type,
            @NotBlank String title,
            @NotNull LocalDate date,
            @DateTimeFormat(pattern = "HH:mm") LocalTime time,
            Long groupId,
            String room,
            @NotNull Long actorId,
            @NotNull Role actorRole) {
    }

    public record NoteRequest(
            @NotNull Long userId,
            @NotBlank String title,
            @NotNull LocalDate date,
            @DateTimeFormat(pattern = "HH:mm") LocalTime time,
            String info) {
    }
}
