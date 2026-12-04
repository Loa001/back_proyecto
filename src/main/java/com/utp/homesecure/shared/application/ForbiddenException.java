package com.utp.homesecure.shared.application;

public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
