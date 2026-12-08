package com.daino.app.notification.service;

import com.daino.app.notification.domain.AbstractNotification;
import com.daino.app.notification.domain.NotificationRepository;
import com.daino.app.shared.domain.DomainAccessDeniedException;
import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationApplicationService {

  private final NotificationRepository notifications;

  public NotificationApplicationService(NotificationRepository notifications) {
    this.notifications = notifications;
  }

  public NotificationRepository.NotificationPage list(UserAccount user, int page) {
    return notifications.findPage(user.id(), Math.max(1, page), 15);
  }

  public NotificationRepository.NotificationDetails details(long id, UserAccount user) {
    return notifications.findDetails(id, user.id())
        .orElseThrow(() -> new DomainNotFoundException("La notificación no existe."));
  }

  public long unreadCount(long userId) {
    return notifications.unreadCount(userId);
  }

  @Transactional
  public void markRead(long id, UserAccount user) {
    if (!notifications.markRead(id, user.id())) {
      throw new DomainNotFoundException("La notificación no existe.");
    }
  }

  @Transactional
  public void markAllRead(UserAccount user) {
    notifications.markAllRead(user.id());
  }

  @Transactional
  public long create(String title, String message, String type, String targetType,
      String targetValue, UserAccount actor) {
    requirePublisher(actor);
    String cleanTarget = targetType == null ? "" : targetType.strip().toLowerCase();
    if (!Set.of("all", "role", "faculty", "group", "user").contains(cleanTarget)) {
      throw new DomainValidationException("Tipo de destinatario no reconocido.");
    }
    if (actor.role() == UserRole.TEACHER) {
      if (!Set.of("all", "group").contains(cleanTarget)) {
        throw new DomainAccessDeniedException(
            "Los profesores pueden enviar avisos a todos o a sus grupos.");
      }
      if ("group".equals(cleanTarget)) {
        long groupId = number(targetValue, "Selecciona uno de tus grupos.");
        if (!notifications.isGroupAssignedToTeacher(groupId, actor.id())) {
          throw new DomainAccessDeniedException(
              "Solo puedes enviar avisos a los grupos que tienes asignados.");
        }
      }
    }
    Set<Long> recipients = notifications.resolveRecipients(cleanTarget, targetValue);
    if (recipients.isEmpty()) {
      throw new DomainValidationException(
          "No hay usuarios activos para el destinatario seleccionado.");
    }
    AbstractNotification notification = AbstractNotification.create(type, title, message);
    return notifications.create(actor.id(), notification,
        cleanTarget, targetValue, recipients);
  }

  public List<NotificationRepository.RecipientOption> users(UserAccount actor) {
    requireAdmin(actor);
    return notifications.users();
  }

  public List<NotificationRepository.RecipientOption> faculties(UserAccount actor) {
    requireAdmin(actor);
    return notifications.faculties();
  }

  public List<NotificationRepository.RecipientOption> groups(UserAccount actor) {
    requirePublisher(actor);
    return notifications.groups(actor.role() == UserRole.TEACHER ? actor.id() : null);
  }

  public boolean canPublish(UserAccount actor) {
    return actor.role() == UserRole.ADMIN || actor.role() == UserRole.TEACHER;
  }

  private void requireAdmin(UserAccount actor) {
    if (actor.role() != UserRole.ADMIN) {
      throw new DomainAccessDeniedException(
          "Solo un administrador puede crear notificaciones.");
    }
  }

  private void requirePublisher(UserAccount actor) {
    if (!canPublish(actor)) {
      throw new DomainAccessDeniedException(
          "Solo administradores y profesores pueden crear avisos.");
    }
  }

  private long number(String value, String message) {
    try {
      return Long.parseLong(value == null ? "" : value.strip());
    } catch (NumberFormatException exception) {
      throw new DomainValidationException(message);
    }
  }
}
