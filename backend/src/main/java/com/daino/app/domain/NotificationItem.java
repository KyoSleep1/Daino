package com.daino.app.domain;

import java.time.LocalDate;

public record NotificationItem(
        long id,
        String tipo,
        String de,
        String asunto,
        String preview,
        String hora,
        boolean leido,
        LocalDate fecha) {

    public NotificationItem withRead(boolean read) {
        return new NotificationItem(id, tipo, de, asunto, preview, hora, read, fecha);
    }
}
