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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.daino.app.api.dto.CalendarResponse;
import com.daino.app.api.dto.ScheduleImportResponse;
import com.daino.app.domain.OfficialSchedule;
import com.daino.app.domain.UserNote;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
public class CalendarController {
    private final DainoDatabaseService store; private final CurrentUser currentUser;
    public CalendarController(DainoDatabaseService store,CurrentUser currentUser){this.store=store;this.currentUser=currentUser;}
    @GetMapping("/calendar") public CalendarResponse calendar(){var user=currentUser.get();return new CalendarResponse(store.notesForUser(user.id()),store.visibleSchedules(user.role(),user.id()));}
    @GetMapping("/schedules") public List<OfficialSchedule> schedules(){var user=currentUser.get();return store.visibleSchedules(user.role(),user.id());}
    @GetMapping("/schedules/{id}") public OfficialSchedule schedule(@PathVariable long id){var user=currentUser.get();return store.schedule(id,user.role(),user.id());}
    @PostMapping(value="/schedules/upload",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
    public ScheduleImportResponse upload(@RequestParam(required=false) Long periodId,@RequestParam MultipartFile file) throws java.io.IOException {
        var user=currentUser.requireAdmin();
        var result=store.uploadSchedules(periodId,file.getBytes(),file.getOriginalFilename(),user.id());
        return new ScheduleImportResponse(result.schedules(),result.warnings());
    }
    @PatchMapping("/schedules/{scheduleId}/slots/{slotId}") public OfficialSchedule updateSlot(@PathVariable long scheduleId,@PathVariable long slotId,@RequestBody SlotRequest request){currentUser.requireAdmin();return store.updateScheduleSlot(scheduleId,slotId,request.courseOfferingId(),request.room());}
    @PatchMapping("/schedules/{scheduleId}/warnings/{warningId}/resolve") public OfficialSchedule resolveWarning(@PathVariable long scheduleId,@PathVariable long warningId){var user=currentUser.requireAdmin();return store.resolveScheduleWarning(scheduleId,warningId,user.id());}
    @PatchMapping("/schedules/{id}/publish") public OfficialSchedule publish(@PathVariable long id){currentUser.requireAdmin();return store.publishSchedule(id);}
    @PatchMapping("/schedules/{id}/archive") public OfficialSchedule archive(@PathVariable long id){currentUser.requireAdmin();return store.archiveSchedule(id);}
    @GetMapping("/notes") public List<UserNote> notes(){return store.notesForUser(currentUser.get().id());}
    @PostMapping("/notes") @ResponseStatus(HttpStatus.CREATED) public UserNote createNote(@Valid @RequestBody NoteRequest request){return store.createNote(currentUser.get().id(),request.title(),request.date(),request.time(),request.info());}
    @PutMapping("/notes/{id}") public UserNote updateNote(@PathVariable long id,@Valid @RequestBody NoteRequest request){return store.updateNote(id,currentUser.get().id(),request.title(),request.date(),request.time(),request.info());}
    @DeleteMapping("/notes/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteNote(@PathVariable long id){store.deleteNote(id,currentUser.get().id());}
    public record SlotRequest(Long courseOfferingId,String room) {}
    public record NoteRequest(@NotBlank String title,@NotNull LocalDate date,@DateTimeFormat(pattern="HH:mm") LocalTime time,String info) {}
}
