package com.daino.app.web.controller;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daino.app.application.schedule.ScheduleApplicationService;
import com.daino.app.controller.exception.ApiException;
import com.daino.app.domain.DomainException;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.web.CurrentWebUser;

@Controller
public class ScheduleWebController {
    private final ScheduleApplicationService schedules;
    private final CurrentWebUser current;

    public ScheduleWebController(ScheduleApplicationService schedules, CurrentWebUser current) {
        this.schedules = schedules;
        this.current = current;
    }

    @GetMapping("/admin/schedules/upload")
    String uploadForm(Authentication authentication, Model model) {
        UserAccount actor = current.require(authentication);
        addUploadModel(model, actor);
        return "schedules/upload";
    }

    @PostMapping("/admin/schedules/upload")
    String upload(@RequestParam(required = false) Long periodId,
            @RequestParam("file") MultipartFile file, Authentication authentication, Model model,
            RedirectAttributes redirect) {
        UserAccount actor = current.require(authentication);
        try {
            var result = schedules.upload(periodId, file.getBytes(), file.getOriginalFilename(), actor);
            if (result.scheduleIds().size() == 1 && result.warnings().isEmpty()) {
                redirect.addFlashAttribute("successMessage", "Horario importado como borrador.");
                return "redirect:/admin/schedules/" + result.scheduleIds().getFirst() + "/review";
            }
            model.addAttribute("importWarnings", result.warnings());
            model.addAttribute("importedIds", result.scheduleIds());
            model.addAttribute("successMessage", result.scheduleIds().size()
                    + " horarios fueron importados como borradores.");
        } catch (DomainException | ApiException | IOException exception) {
            model.addAttribute("errorMessage", safeMessage(exception));
        }
        addUploadModel(model, actor);
        return "schedules/upload";
    }

    @GetMapping("/admin/schedules/{id}/review")
    String review(@PathVariable long id, Authentication authentication, Model model) {
        UserAccount actor = current.require(authentication);
        model.addAttribute("pageTitle", "Revisar horario");
        model.addAttribute("schedule", schedules.review(id, actor));
        model.addAttribute("offerings", schedules.offerings(id, actor));
        return "schedules/review";
    }

    @PostMapping("/admin/schedules/{id}/blocks/{slotId}")
    String assign(@PathVariable long id, @PathVariable long slotId,
            @RequestParam long courseOfferingId, @RequestParam(required = false) String room,
            Authentication authentication, RedirectAttributes redirect) {
        return action(id, redirect, "Bloque relacionado correctamente.", () -> schedules.assign(
                id, slotId, courseOfferingId, room, current.require(authentication)));
    }

    @PostMapping("/admin/schedules/{id}/warnings/{warningId}/resolve")
    String resolve(@PathVariable long id, @PathVariable long warningId,
            Authentication authentication, RedirectAttributes redirect) {
        return action(id, redirect, "Advertencia resuelta.", () -> schedules.resolve(id, warningId,
                current.require(authentication)));
    }

    @PostMapping("/admin/schedules/{id}/publish")
    String publish(@PathVariable long id, Authentication authentication,
            RedirectAttributes redirect) {
        return action(id, redirect, "Horario publicado correctamente.",
                () -> schedules.publish(id, current.require(authentication)));
    }

    @PostMapping("/admin/schedules/{id}/archive")
    String archive(@PathVariable long id, Authentication authentication,
            RedirectAttributes redirect) {
        return action(id, redirect, "Horario archivado.",
                () -> schedules.archive(id, current.require(authentication)));
    }

    private String action(long id, RedirectAttributes redirect, String success, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", success);
        } catch (DomainException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/schedules/" + id + "/review";
    }

    private void addUploadModel(Model model, UserAccount actor) {
        model.addAttribute("pageTitle", "Importar horarios");
        model.addAttribute("periods", schedules.periods(actor));
        model.addAttribute("recentSchedules", schedules.recent(actor));
    }

    private String safeMessage(Exception exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? "No se pudo leer el archivo seleccionado." : exception.getMessage();
    }
}
