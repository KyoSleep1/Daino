package com.daino.app.api;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.daino.app.domain.NotificationItem;
import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController @RequestMapping("/notifications")
public class NotificationController {
    private final DainoDatabaseService store; private final CurrentUser currentUser;
    public NotificationController(DainoDatabaseService store,CurrentUser currentUser){this.store=store;this.currentUser=currentUser;}
    @GetMapping public List<NotificationItem> notifications(){return store.notificationsForUser(currentUser.get().id());}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public NotificationItem create(@Valid @RequestBody NotificationRequest request){var user=currentUser.requireAdmin();return store.createNotification(user.id(),request.title(),request.message(),request.type(),request.targets());}
    @GetMapping("/unread-count") public UnreadCountResponse unreadCount(){long count=store.notificationsForUser(currentUser.get().id()).stream().filter(item->!item.read()).count();return new UnreadCountResponse(count);}
    @PatchMapping("/{id}/read") public NotificationItem open(@PathVariable long id){return store.openNotification(id,currentUser.get().id());}
    @PatchMapping("/read-all") @ResponseStatus(HttpStatus.NO_CONTENT) public void readAll(){store.markAllNotificationsRead(currentUser.get().id());}
    public record NotificationRequest(@NotBlank String title,@NotBlank String message,@NotBlank String type,List<DainoDatabaseService.NotificationTargetInput> targets) {}
    public record UnreadCountResponse(long unread) {}
}
