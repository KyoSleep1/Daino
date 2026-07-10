package com.daino.app.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.domain.NotificationItem;
import com.daino.app.service.DainoDatabaseService;
import com.daino.app.security.CurrentUser;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public NotificationController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<NotificationItem> notifications() {
        return store.notificationsForUser(currentUser.get().id());
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount() {
        long count = store.notificationsForUser(currentUser.get().id()).stream().filter(notification -> !notification.read()).count();
        return new UnreadCountResponse(count);
    }

    @PatchMapping("/{id}/read")
    public NotificationItem openNotification(@PathVariable long id) {
        return store.openNotification(id, currentUser.get().id());
    }

    @PatchMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        store.markAllNotificationsRead(currentUser.get().id());
    }

    public record UnreadCountResponse(long unread) {
    }
}
