package com.daino.app.domain;

public final class DomainAccessDeniedException extends DomainException {
    public DomainAccessDeniedException(String message) {
        super(message);
    }
}
