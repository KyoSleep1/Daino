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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.daino.app.api.dto.CalendarResponse;
import com.daino.app.domain.GroupCalendar;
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
        return new CalendarResponse(store.notesForUser(userId), store.visibleGroupCalendars(role, userId));
    }

    @GetMapping("/groups/{groupId}/calendar")
    public GroupCalendar groupCalendar(@PathVariable long groupId, @RequestParam long actorId, @RequestParam Role actorRole) {
        return store.groupCalendar(groupId, actorId, actorRole);
    }

    @PostMapping(value = "/groups/{groupId}/calendar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GroupCalendar uploadGroupCalendar(@PathVariable long groupId, @RequestParam MultipartFile file,
            @RequestParam long actorId, @RequestParam Role actorRole) throws java.io.IOException {
        return store.uploadGroupCalendar(groupId, file.getBytes(), file.getOriginalFilename(), actorId, actorRole);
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

    public record NoteRequest(
            @NotNull Long userId,
            @NotBlank String title,
            @NotNull LocalDate date,
            @DateTimeFormat(pattern = "HH:mm") LocalTime time,
            String info) {
    }
}
