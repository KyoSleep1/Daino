package com.daino.app.notification.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface NotificationRepository {

  NotificationPage findPage(long userId, int page, int size);

  Optional<NotificationDetails> findDetails(long notificationId, long userId);

  long unreadCount(long userId);

  boolean markRead(long notificationId, long userId);

  void markAllRead(long userId);

  Set<Long> resolveRecipients(String targetType, String targetValue);

  long create(long actorId, AbstractNotification notification, String targetType, String targetValue,
      Set<Long> recipients);

  List<RecipientOption> users();

  List<RecipientOption> faculties();

  List<RecipientOption> groups(Long teacherId);

  boolean isGroupAssignedToTeacher(long groupId, long teacherId);

  record NotificationItem(long id, String sender, AbstractNotification notification,
                          boolean read, LocalDateTime createdAt) {

    public String type() {
      return notification.getType();
    }

    public String title() {
      return notification.title();
    }

    public String preview() {
      return notification.preview();
    }

  }

  record NotificationPage(List<NotificationItem> items, long totalItems, int page, int size) {

    public int totalPages() {
      return Math.max(1, (int) Math.ceil((double) totalItems / size));
    }
  }

  record NotificationDetails(long id, String sender, AbstractNotification notification,
                             boolean read, LocalDateTime createdAt) {

    public String type() {
      return notification.getType();
    }

    public String title() {
      return notification.title();
    }

    public String message() {
      return notification.message();
    }

  }

  record RecipientOption(long id, String label) {

  }
}
