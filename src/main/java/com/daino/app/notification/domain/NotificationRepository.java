package com.daino.app.notification.domain;

import com.daino.app.notification.domain.NotificationContent;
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

  long create(long actorId, NotificationContent content, String targetType, String targetValue,
      Set<Long> recipients);

  List<RecipientOption> users();

  List<RecipientOption> faculties();

  List<RecipientOption> groups(Long teacherId);

  boolean isGroupAssignedToTeacher(long groupId, long teacherId);

  record NotificationItem(long id, String type, String sender, String title, String preview,
                          boolean read, LocalDateTime createdAt) {

  }

  record NotificationPage(List<NotificationItem> items, long totalItems, int page, int size) {

    public int totalPages() {
      return Math.max(1, (int) Math.ceil((double) totalItems / size));
    }
  }

  record NotificationDetails(long id, String type, String sender, String title, String message,
                             boolean read, LocalDateTime createdAt) {

  }

  record RecipientOption(long id, String label) {

  }
}
