package com.daino.app.domain;

import java.time.LocalDate;

public record NotificationItem(
        long id,
        String type,
        String sender,
        String subject,
        String preview,
        String time,
        boolean read,
        LocalDate date) {

    public NotificationItem withRead(boolean read) {
        return new NotificationItem(id, type, sender, subject, preview, time, read, date);
    }
}
