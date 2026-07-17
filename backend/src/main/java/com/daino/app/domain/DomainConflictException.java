package com.daino.app.domain;

public final class DomainConflictException extends DomainException {
    public DomainConflictException(String message) {
        super(message);
    }
}
