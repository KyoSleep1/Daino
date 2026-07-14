package com.daino.app.model;

import java.time.LocalDate;

public class NotificationItem {
    private long id;
    private String type;
    private String sender;
    private String subject;
    private String preview;
    private String time;
    private boolean read;
    private LocalDate date;

    public NotificationItem withRead(boolean read) {
        return new NotificationItem(id, type, sender, subject, preview, time, read, date);
    }

    public NotificationItem() {
    }

    public NotificationItem(long id, String type, String sender, String subject, String preview, String time,
            boolean read, LocalDate date) {
        this.id = id;
        this.type = type;
        this.sender = sender;
        this.subject = subject;
        this.preview = preview;
        this.time = time;
        this.read = read;
        this.date = date;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getPreview() {
        return preview;
    }

    public void setPreview(String preview) {
        this.preview = preview;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }
}
